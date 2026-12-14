package com.example.banggaiterkini.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.banggaiterkini.data.model.NewsArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

interface BookmarkStore {
    val bookmarks: Flow<List<NewsArticle>>
    fun isBookmarked(articleId: Long): Flow<Boolean>
    suspend fun getById(articleId: Long): NewsArticle?
    suspend fun toggle(article: NewsArticle): Boolean
    suspend fun remove(articleId: Long)
}

class SqliteBookmarkStore(
    context: Context,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : BookmarkStore {

    private val dbHelper = BookmarkDbHelper(context.applicationContext)
    private val state = MutableStateFlow(loadAllSync())

    override val bookmarks: Flow<List<NewsArticle>> = state.asStateFlow()

    override fun isBookmarked(articleId: Long): Flow<Boolean> =
        bookmarks.map { list -> list.any { it.id == articleId } }

    override suspend fun getById(articleId: Long): NewsArticle? = withContext(Dispatchers.IO) {
        state.value.firstOrNull { it.id == articleId } ?: queryByIdSync(articleId)
    }

    override suspend fun toggle(article: NewsArticle): Boolean = withContext(Dispatchers.IO) {
        val exists = queryByIdSync(article.id) != null
        val db = dbHelper.writableDatabase
        if (exists) {
            db.delete(TABLE_BOOKMARKS, "$COL_ID = ?", arrayOf(article.id.toString()))
        } else {
            val values = ContentValues().apply {
                put(COL_ID, article.id)
                put(COL_PAYLOAD, json.encodeToString(article))
                put(COL_SAVED_AT, System.currentTimeMillis())
            }
            db.insertWithOnConflict(TABLE_BOOKMARKS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
        }
        state.value = loadAllSync()
        !exists
    }

    override suspend fun remove(articleId: Long) = withContext(Dispatchers.IO) {
        dbHelper.writableDatabase.delete(TABLE_BOOKMARKS, "$COL_ID = ?", arrayOf(articleId.toString()))
        state.value = loadAllSync()
    }

    private fun loadAllSync(): List<NewsArticle> {
        val result = mutableListOf<NewsArticle>()
        dbHelper.readableDatabase.query(
            TABLE_BOOKMARKS,
            arrayOf(COL_PAYLOAD),
            null,
            null,
            null,
            null,
            "$COL_SAVED_AT DESC",
        ).use { cursor ->
            val payloadIdx = cursor.getColumnIndexOrThrow(COL_PAYLOAD)
            while (cursor.moveToNext()) {
                runCatching {
                    json.decodeFromString<NewsArticle>(cursor.getString(payloadIdx))
                }.getOrNull()?.let { result += it }
            }
        }
        return result
    }

    private fun queryByIdSync(articleId: Long): NewsArticle? {
        dbHelper.readableDatabase.query(
            TABLE_BOOKMARKS,
            arrayOf(COL_PAYLOAD),
            "$COL_ID = ?",
            arrayOf(articleId.toString()),
            null,
            null,
            null,
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            val payload = cursor.getString(cursor.getColumnIndexOrThrow(COL_PAYLOAD))
            return runCatching { json.decodeFromString<NewsArticle>(payload) }.getOrNull()
        }
    }

    private class BookmarkDbHelper(context: Context) :
        SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE $TABLE_BOOKMARKS (
                    $COL_ID INTEGER PRIMARY KEY,
                    $COL_PAYLOAD TEXT NOT NULL,
                    $COL_SAVED_AT INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    private companion object {
        const val DB_NAME = "banggai_terkini_bookmarks.db"
        const val DB_VERSION = 1
        const val TABLE_BOOKMARKS = "bookmarks"
        const val COL_ID = "id"
        const val COL_PAYLOAD = "payload"
        const val COL_SAVED_AT = "saved_at"
    }
}
