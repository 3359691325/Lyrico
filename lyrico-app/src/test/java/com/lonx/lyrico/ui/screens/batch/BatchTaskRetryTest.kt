package com.lonx.lyrico.ui.screens.batch

import com.lonx.lyrico.data.batch.BatchTaskStatus
import com.lonx.lyrico.data.batch.BatchTaskType
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.data.db.entity.BatchTaskItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchTaskRetryTest {

    private fun task(status: BatchTaskStatus) = BatchTaskEntity(
        taskId = "task-1",
        type = BatchTaskType.MATCH_METADATA,
        status = status,
        total = 3,
        current = 3,
        successCount = 1,
        failureCount = 1,
        skippedCount = 1,
        currentFile = null,
        configJson = "{}",
        errorMessage = null,
        workId = null,
        startedAt = 2L,
        finishedAt = 3L,
        createdAt = 1L,
        updatedAt = 3L
    )

    private fun item(id: String, uri: String, status: BatchTaskStatus, fileName: String) =
        BatchTaskItemEntity(
            itemId = id,
            taskId = "task-1",
            mediaId = 10L,
            songUri = uri,
            filePath = "/music/$fileName",
            fileName = fileName,
            status = status,
            progress = 1f,
            resultJson = null,
            errorMessage = if (status == BatchTaskStatus.FAILED) "timeout" else null,
            createdAt = 1L,
            updatedAt = 2L
        )

    @Test
    fun cannotRetryWhileTaskIsRunningOrQueued() {
        val items = listOf(item("1", "content://1", BatchTaskStatus.FAILED, "a.flac"))
        assertFalse(canRetryFailedItems(task(BatchTaskStatus.RUNNING), items))
        assertFalse(canRetryFailedItems(task(BatchTaskStatus.QUEUED), items))
        assertTrue(extractFailedSongFiles(task(BatchTaskStatus.RUNNING), items).isEmpty())
    }

    @Test
    fun extractsOnlyDistinctFailedItemsForFinishedTask() {
        val items = listOf(
            item("1", "content://ok", BatchTaskStatus.SUCCEEDED, "ok.flac"),
            item("2", "content://fail1", BatchTaskStatus.FAILED, "fail1.flac"),
            item("3", "content://skip", BatchTaskStatus.SKIPPED, "skip.flac"),
            item("4", "content://fail1", BatchTaskStatus.FAILED, "fail1.flac"),
            item("5", "content://fail2", BatchTaskStatus.FAILED, "fail2.mp3"),
        )
        val finishedTask = task(BatchTaskStatus.SUCCEEDED)

        assertTrue(canRetryFailedItems(finishedTask, items))
        val extracted = extractFailedSongFiles(finishedTask, items)
        assertEquals(listOf("content://fail1", "content://fail2"), extracted.map { it.uri })
        assertEquals(listOf("fail1.flac", "fail2.mp3"), extracted.map { it.fileName })
    }
}
