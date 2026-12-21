package com.zhouyongxin.xagnthub.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ModelConfigDao {
    @Query("SELECT * FROM model_configs ORDER BY id ASC")
    fun observeAll(): Flow<List<ModelConfigEntity>>

    @Query("SELECT * FROM model_configs WHERE id = :id")
    suspend fun getById(id: Long): ModelConfigEntity?

    @Query("SELECT * FROM model_configs ORDER BY id ASC")
    suspend fun getAll(): List<ModelConfigEntity>

    @Query("SELECT COUNT(*) FROM model_configs")
    suspend fun count(): Int

    @Insert
    suspend fun insert(config: ModelConfigEntity): Long

    @Update
    suspend fun update(config: ModelConfigEntity)

    @Delete
    suspend fun delete(config: ModelConfigEntity)

    @Query("UPDATE model_configs SET callCount = callCount + 1 WHERE id = :id")
    suspend fun incrementCallCount(id: Long)
}

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ConversationEntity>>

    @Insert
    suspend fun insert(conversation: ConversationEntity): Long

    @Update
    suspend fun update(conversation: ConversationEntity)

    @Delete
    suspend fun delete(conversation: ConversationEntity)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesOf(conversationId: Long)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    fun observeFor(conversationId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    suspend fun listFor(conversationId: Long): List<MessageEntity>

    @Insert
    suspend fun insert(message: MessageEntity): Long

    @Query("SELECT COUNT(*) FROM messages")
    fun observeCount(): Flow<Int>
}

@Dao
interface AgentDao {
    @Query("SELECT * FROM agents ORDER BY id ASC")
    fun observeAll(): Flow<List<AgentEntity>>

    @Query("SELECT COUNT(*) FROM agents")
    suspend fun count(): Int

    @Insert
    suspend fun insert(agent: AgentEntity): Long

    @Update
    suspend fun update(agent: AgentEntity)

    @Delete
    suspend fun delete(agent: AgentEntity)
}

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automation_tasks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AutomationTaskEntity>>

    @Insert
    suspend fun insert(task: AutomationTaskEntity): Long

    @Update
    suspend fun update(task: AutomationTaskEntity)

    @Delete
    suspend fun delete(task: AutomationTaskEntity)
}
