package com.lonx.lyrico.ui.screens.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.data.batch.BatchTaskRepository
import com.lonx.lyrico.data.batch.BatchTaskStatus
import com.lonx.lyrico.data.db.dao.SongFileRow
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.data.db.entity.BatchTaskItemEntity
import com.lonx.lyrico.worker.BatchTaskScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BatchTaskDetailViewModel(
    private val taskId: String,
    private val batchTaskRepository: BatchTaskRepository,
    private val batchTaskScheduler: BatchTaskScheduler
) : ViewModel() {
    val task: StateFlow<BatchTaskEntity?> = batchTaskRepository.observeTask(taskId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val items: StateFlow<List<BatchTaskItemEntity>> = batchTaskRepository.observeItems(taskId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    private val _isRetrying = MutableStateFlow(false)
    val isRetrying: StateFlow<Boolean> = _isRetrying.asStateFlow()

    fun cancelTask() {
        batchTaskScheduler.cancel(taskId)
        viewModelScope.launch {
            batchTaskRepository.markCancelled(taskId)
        }
    }

    fun retryFailedItems(onTaskCreated: (String) -> Unit) {
        if (_isRetrying.value) return
        val currentTask = task.value ?: return
        val failedSongs = extractFailedSongFiles(currentTask, items.value)
        if (failedSongs.isEmpty()) return

        _isRetrying.value = true
        viewModelScope.launch {
            try {
                val newTaskId = batchTaskScheduler.schedule(
                    type = currentTask.type,
                    songs = failedSongs,
                    configJson = currentTask.configJson
                )
                onTaskCreated(newTaskId)
            } finally {
                _isRetrying.value = false
            }
        }
    }
}

internal fun canRetryFailedItems(
    task: BatchTaskEntity?,
    items: List<BatchTaskItemEntity>
): Boolean {
    if (task == null) return false
    if (task.status == BatchTaskStatus.RUNNING || task.status == BatchTaskStatus.QUEUED) return false
    return items.any { it.status == BatchTaskStatus.FAILED }
}

internal fun extractFailedSongFiles(
    task: BatchTaskEntity?,
    items: List<BatchTaskItemEntity>
): List<SongFileRow> {
    if (!canRetryFailedItems(task, items)) return emptyList()
    return items
        .asSequence()
        .filter { it.status == BatchTaskStatus.FAILED }
        .distinctBy { it.songUri }
        .map { item ->
            SongFileRow(
                mediaId = item.mediaId,
                uri = item.songUri,
                filePath = item.filePath.orEmpty(),
                fileName = item.fileName
            )
        }
        .toList()
}
