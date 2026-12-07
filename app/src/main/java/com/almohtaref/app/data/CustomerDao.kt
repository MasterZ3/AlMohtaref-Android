package com.almohtaref.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers WHERE archived = 0 AND (:query = '' OR name LIKE '%' || :query || '%' OR phone LIKE '%' || :query || '%') ORDER BY updatedAt DESC")
    fun observeCustomers(query: String): Flow<List<Customer>>

    @Query("SELECT COUNT(*) FROM customers WHERE archived = 0")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): Customer?

    @Query("SELECT * FROM customers WHERE phone = :phone AND archived = 0 LIMIT 1")
    suspend fun findByPhone(phone: String): Customer?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(customer: Customer)

    @Update
    suspend fun update(customer: Customer)

    @Query("UPDATE customers SET archived = 1, updatedAt = :now WHERE id = :id")
    suspend fun archive(id: String, now: Long = System.currentTimeMillis())
}
