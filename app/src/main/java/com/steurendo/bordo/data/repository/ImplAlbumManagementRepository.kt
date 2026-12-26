package com.steurendo.bordo.data.repository

import android.content.Context
import android.util.AtomicFile
import androidx.core.util.readText
import androidx.core.util.writeText
import com.google.gson.GsonBuilder
import com.steurendo.bordo.data.db.entities.AlbumEntity
import com.steurendo.bordo.data.mapper.toData
import com.steurendo.bordo.data.mapper.toDomain
import com.steurendo.bordo.domain.model.Album
import com.steurendo.bordo.domain.repository.AlbumManagementRepository
import com.steurendo.bordo.utils.Logger
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject

/*
Repository used for the interactions inside the application related to the album inside the DB
*/

class ImplAlbumManagementRepository @Inject constructor(
    @ApplicationContext context: Context
) : AlbumManagementRepository {
    private val gson = GsonBuilder().setDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ").create()
    private val draftFile = AtomicFile(File(context.noBackupFilesDir, "current_album.json"))
    private var album: Album? = null

    override fun setAlbum(album: Album) {
        this.album = album
        saveDraft(album)
    }

    override fun getAlbum(): Album = album ?: readDraft().also { album = it }

    private fun saveDraft(album: Album) {
        try {
            draftFile.writeText(gson.toJson(album.toData()))
        } catch (e: IOException) {
            Logger.e("Unable to save the current album: $e", "saveDraft")
        }
    }

    private fun readDraft(): Album =
        gson.fromJson(draftFile.readText(), AlbumEntity::class.java).toDomain()
}
