package com.sanad.hadith.data

import com.sanad.hadith.core.database.content.ChapterWithCounts
import com.sanad.hadith.core.database.content.CollectionWithCount
import com.sanad.hadith.core.database.content.HadithRow
import com.sanad.hadith.domain.model.AttributedGrading
import com.sanad.hadith.domain.model.Chapter
import com.sanad.hadith.domain.model.HadithCollection
import com.sanad.hadith.domain.model.HadithDetail
import com.sanad.hadith.domain.model.HadithSummary
import com.sanad.hadith.domain.model.NarratorLink
import com.sanad.hadith.domain.model.Provenance
import com.sanad.hadith.domain.model.SourceReference
import com.sanad.hadith.domain.repository.LibraryRepository

class RoomLibraryRepository(private val provider: ContentDaoProvider) : LibraryRepository {

    override suspend fun collections() = provider.dao().collectionsWithCounts().map { it.toModel() }

    override suspend fun collection(id: String) = provider.dao().collectionWithCount(id)?.toModel()

    override suspend fun chapter(id: Long) = provider.dao().chapter(id)?.toModel()

    override suspend fun chapters(collectionId: String, parentId: Long?) =
        provider.dao().chapters(collectionId, parentId).map { it.toModel() }

    override suspend fun hadiths(collectionId: String, chapterId: Long?, afterSortIndex: Int, limit: Int): List<HadithSummary> {
        val dao = provider.dao()
        val rows = if (chapterId != null) dao.hadithsInChapter(chapterId, afterSortIndex, limit)
        else dao.hadithsInCollection(collectionId, afterSortIndex, limit)
        return rows.map { it.toModel() }
    }

    override suspend fun hadith(key: String): HadithDetail? {
        val dao = provider.dao()
        val h = dao.hadithByKey(key) ?: return null
        val collection = dao.collectionWithCount(h.collectionId) ?: return null
        val meta = dao.datasetMetadata(collection.collection.datasetId) ?: return null
        val path = buildList {
            var id = h.chapterId
            while (id != null) {
                val c = dao.chapter(id) ?: break
                add(0, c.toModel())
                id = c.chapter.parentId
            }
        }
        return HadithDetail(
            summary = HadithSummary(h.key, h.collectionId, collection.collection.nameAr, h.hadithNumber, h.sortIndex, h.canonicalText),
            isnadText = h.isnadText,
            matnText = h.matnText,
            chapterPath = path,
            canonicalReference = h.canonicalReference,
            references = dao.references(h.id).map {
                SourceReference(it.volume, it.page, it.hadithNumber, it.edition, it.numberingScheme, it.sourceIdentifier)
            },
            narrators = dao.narrators(h.id).map { NarratorLink(it.nameAr, it.role, it.position) },
            gradings = dao.gradings(h.id).map { AttributedGrading(it.scholarName, it.gradingText, it.gradingReference, it.dateOrEdition) },
            provenance = Provenance(
                datasetId = meta.datasetId, datasetVersion = meta.datasetVersion, sourceName = meta.sourceName,
                sourceReference = meta.sourceReference, license = meta.license, licenseEvidence = meta.licenseEvidence,
                textSha256 = h.canonicalTextSha256, importDate = meta.importDate,
            ),
        )
    }

    override suspend fun summaries(keys: Collection<String>): Map<String, HadithSummary> {
        if (keys.isEmpty()) return emptyMap()
        val dao = provider.dao()
        return keys.distinct().chunked(500).flatMap { dao.hadithsByKeys(it) }.associate { it.key to it.toModel() }
    }

    override suspend fun hadithForDay(epochDay: Long): HadithSummary? {
        val dao = provider.dao()
        val count = dao.hadithCount()
        if (count == 0) return null
        return dao.hadithAtPosition(Math.floorMod(epochDay, count.toLong()).toInt())?.toModel()
    }
}

internal fun HadithRow.toModel() = HadithSummary(key, collectionId, collectionName, hadithNumber, sortIndex, canonicalText)

private fun CollectionWithCount.toModel() = HadithCollection(
    collection.id, collection.nameAr, collection.nameEn, collection.author, collection.description, hadithCount,
)

private fun ChapterWithCounts.toModel() = Chapter(
    chapter.id, chapter.collectionId, chapter.parentId, chapter.level, chapter.sourceNumber, chapter.nameAr, childCount, hadithCount,
)
