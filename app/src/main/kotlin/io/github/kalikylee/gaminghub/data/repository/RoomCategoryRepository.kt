package io.github.kalikylee.gaminghub.data.repository

import io.github.kalikylee.gaminghub.data.db.CategoryDao
import io.github.kalikylee.gaminghub.domain.model.Category
import io.github.kalikylee.gaminghub.domain.repository.CategoryRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomCategoryRepository @Inject constructor(
    private val dao: CategoryDao,
) : CategoryRepository {

    override fun observeCategories(): Flow<List<Category>> =
        dao.observeAll().map { list -> list.map { Category(it.id, it.name) } }

    override suspend fun create(name: String): Long {
        val clean = requireNotNull(Category.cleanName(name)) { "Nome de categoria inválido" }
        return dao.createIfAbsent(clean)
    }

    override suspend fun delete(id: Long) {
        dao.deleteWithLinks(id)
    }
}
