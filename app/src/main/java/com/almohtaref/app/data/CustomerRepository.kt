package com.almohtaref.app.data

import kotlinx.coroutines.flow.Flow

class CustomerRepository(private val dao: CustomerDao) {
    fun observeCustomers(query: String): Flow<List<Customer>> = dao.observeCustomers(query)
    fun observeCount(): Flow<Int> = dao.observeCount()

    suspend fun save(customer: Customer) {
        require(customer.name.isNotBlank()) { "اسم العميل مطلوب" }
        require(customer.phone.isNotBlank()) { "رقم الهاتف مطلوب" }
        val duplicate = dao.findByPhone(customer.phone.trim())
        require(duplicate == null || duplicate.id == customer.id) { "رقم الهاتف مسجل لعميل آخر" }
        if (dao.findById(customer.id) == null) dao.insert(customer.copy(
            name = customer.name.trim(), phone = customer.phone.trim(),
            address = customer.address.trim(), notes = customer.notes.trim()
        )) else dao.update(customer.copy(
            name = customer.name.trim(), phone = customer.phone.trim(),
            address = customer.address.trim(), notes = customer.notes.trim(),
            updatedAt = System.currentTimeMillis()
        ))
    }

    suspend fun archive(id: String) = dao.archive(id)
}
