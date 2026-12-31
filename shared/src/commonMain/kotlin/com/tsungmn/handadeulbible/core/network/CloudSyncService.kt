package com.tsungmn.handadeulbible.core.network

import com.tsungmn.handadeulbible.core.platform.LocalBackupFileHandler
import com.tsungmn.handadeulbible.domain.backup.HandadeulBackupCodec
import com.tsungmn.handadeulbible.domain.backup.HandadeulBackupSnapshot
import com.tsungmn.handadeulbible.domain.sync.CloudSyncAccount
import com.tsungmn.handadeulbible.domain.sync.HandadeulSnapshotMerger
import com.tsungmn.handadeulbible.domain.sync.SyncMergeResult

/**
 * 선택적 클라우드 동기화 어댑터 (Phase 6.3)
 * - 추후 Supabase / Firebase / Google Drive / iCloud Drive 백엔드를 UI·저장소 변경 없이 교체 연결
 */
interface CloudSyncService {
    suspend fun syncSnapshot(
        account: CloudSyncAccount,
        localSnapshot: HandadeulBackupSnapshot,
        nowEpochMs: Long,
    ): Result<SyncMergeResult>
}

/**
 * ₩0 오프라인 안전 로컬 동기화 금고 어댑터
 * - 원격 서버 미연결 상태에서도 계정별 스냅샷 병합·충돌 해결 플로우를 동일하게 동작/검증
 */
class LocalVaultCloudSyncService(
    private val fileHandler: LocalBackupFileHandler,
) : CloudSyncService {

    override suspend fun syncSnapshot(
        account: CloudSyncAccount,
        localSnapshot: HandadeulBackupSnapshot,
        nowEpochMs: Long,
    ): Result<SyncMergeResult> = runCatching {
        val vaultFileName = vaultFileNameFor(account)
        val existingRemote = fileHandler.readBackupFile(vaultFileName)
            .getOrNull()
            ?.let { raw -> HandadeulBackupCodec.decodeJson(raw).getOrNull() }

        val mergeResult = if (existingRemote != null) {
            HandadeulSnapshotMerger.merge(
                local = localSnapshot,
                remote = existingRemote,
                mergedAtEpochMs = nowEpochMs,
            )
        } else {
            HandadeulSnapshotMerger.merge(
                local = localSnapshot,
                remote = localSnapshot,
                mergedAtEpochMs = nowEpochMs,
            )
        }

        val encoded = HandadeulBackupCodec.encodeJson(mergeResult.mergedSnapshot)
        val saved = fileHandler.saveTextFile(
            fileName = vaultFileName,
            content = encoded,
            mimeType = "application/json",
        )
        check(saved.success) { saved.message }
        mergeResult
    }

    private fun vaultFileNameFor(account: CloudSyncAccount): String {
        val sanitized = account.email
            .trim()
            .lowercase()
            .replace(Regex("[^a-z0-9._-]"), "_")
            .take(40)
            .ifEmpty { "default" }
        return "handadeul_cloud_vault_${account.provider.name.lowercase()}_$sanitized.json"
    }
}
