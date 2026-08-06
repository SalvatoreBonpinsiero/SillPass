package com.example.data.local

import kotlinx.coroutines.flow.Flow

class PasswordRepository(private val dao: PasswordDao) {

    val allPasswords: Flow<List<PasswordEntity>> = dao.getAllPasswords()

    fun searchPasswords(query: String): Flow<List<PasswordEntity>> = dao.searchPasswords(query)

    fun getByCategory(category: String): Flow<List<PasswordEntity>> = dao.getPasswordsByCategory(category)

    suspend fun getById(id: Long): PasswordEntity? = dao.getPasswordById(id)

    suspend fun savePassword(entity: PasswordEntity): Long = dao.insertPassword(entity)

    suspend fun deletePassword(entity: PasswordEntity) = dao.deletePassword(entity)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun prepopulateIfEmpty() {
        if (dao.getCount() == 0) {
            val sampleItems = listOf(
                PasswordEntity(
                    title = "Google Account",
                    username = "manso.dev@gmail.com",
                    password = "gP9#xK2\$mL8!qZ",
                    category = "Web",
                    websiteUrl = "google.com",
                    notes = "Primary email & Google Play developer account",
                    isFavorite = true
                ),
                PasswordEntity(
                    title = "VKontakte",
                    username = "+79991234567",
                    password = "vK8!SillPass#2026",
                    category = "Social",
                    websiteUrl = "vk.com",
                    notes = "Personal profile",
                    isFavorite = true
                ),
                PasswordEntity(
                    title = "Telegram",
                    username = "@manso_cloud",
                    password = "Tg7\$9283#PassWord",
                    category = "Social",
                    websiteUrl = "telegram.org",
                    notes = "2FA Cloud Password",
                    isFavorite = true
                ),
                PasswordEntity(
                    title = "Yandex ID",
                    username = "mansotaliba",
                    password = "Yn4@Security\$2026",
                    category = "Web",
                    websiteUrl = "yandex.ru",
                    notes = "Yandex Cloud and Plus subscription",
                    isFavorite = false
                ),
                PasswordEntity(
                    title = "SberBank / Tinkoff",
                    username = "client_77810",
                    password = "Sb#9918237!Bank",
                    category = "Finance",
                    websiteUrl = "sberbank.ru",
                    notes = "Online banking portal",
                    isFavorite = false
                )
            )
            dao.insertAll(sampleItems)
        }
    }
}
