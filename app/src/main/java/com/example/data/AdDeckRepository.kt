package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdDeckRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "You must be signed in with Google to access saved ad decks."
        }
        return uid
    }

    private fun userDecksCollection(uid: String) =
        db.collection("users").document(uid).collection("decks")

    fun observeDecks(): Flow<List<AdDeck>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/decks"
        emitAll(
            userDecksCollection(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdDeck::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createDeck(deck: AdDeck): Result<AdDeck> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/decks"
        return try {
            val uid = requireUserId()
            val safeTitle = deck.title.trim().take(120).ifBlank { "${deck.brandName.trim()} Campaign" }
            val safeBrand = deck.brandName.trim().take(80)
            val safeBrief = deck.productBrief.trim().take(600)
            val safeTagline = deck.tagline.trim().take(160)
            val safeSlides = deck.slides.take(8)
            require(safeBrand.isNotBlank()) { "Brand name must not be blank." }
            require(safeBrief.isNotBlank()) { "Product brief must not be blank." }
            require(safeSlides.isNotEmpty()) { "Deck must contain at least one slide." }

            val docRef = userDecksCollection(uid).document()
            docPath = docRef.path

            val rawPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to safeTitle,
                "brandName" to safeBrand,
                "productBrief" to safeBrief,
                "platform" to AdPlatform.fromRaw(deck.platform).name,
                "tone" to AdTone.fromRaw(deck.tone).name,
                "themeId" to deck.themeId,
                "tagline" to safeTagline.ifBlank { null },
                "slides" to safeSlides.map { it.toMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            // Omit null optional keys to match firestore.rules optionality
            val payload = rawPayload.filterValues { it != null }.mapValues { it.value as Any }

            docRef.set(payload).await()
            Result.success(
                deck.copy(
                    id = docRef.id,
                    userId = uid,
                    title = safeTitle,
                    brandName = safeBrand,
                    productBrief = safeBrief,
                    tagline = safeTagline,
                    slides = safeSlides,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDeckSlides(deckId: String, slides: List<AdSlide>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/decks/$deckId"
        return try {
            val uid = requireUserId()
            require(deckId.isNotBlank()) { "Deck ID must not be blank." }
            val safeSlides = slides.take(8)
            require(safeSlides.isNotEmpty()) { "Deck must keep at least one slide." }
            val docRef = userDecksCollection(uid).document(deckId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "slides" to safeSlides.map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDeckTheme(deckId: String, themeId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/decks/$deckId"
        return try {
            val uid = requireUserId()
            require(deckId.isNotBlank()) { "Deck ID must not be blank." }
            val docRef = userDecksCollection(uid).document(deckId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "themeId" to themeId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDeckMetadata(
        deckId: String,
        title: String,
        tagline: String,
        themeId: String,
        slides: List<AdSlide>,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/decks/$deckId"
        return try {
            val uid = requireUserId()
            require(deckId.isNotBlank()) { "Deck ID must not be blank." }
            val safeTitle = title.trim().take(120)
            require(safeTitle.isNotBlank()) { "Title must not be blank." }
            val docRef = userDecksCollection(uid).document(deckId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to safeTitle,
                    "tagline" to tagline.trim().take(160),
                    "themeId" to themeId,
                    "slides" to slides.take(8).map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDeck(deckId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/decks/$deckId"
        return try {
            val uid = requireUserId()
            require(deckId.isNotBlank()) { "Deck ID must not be blank." }
            val docRef = userDecksCollection(uid).document(deckId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
