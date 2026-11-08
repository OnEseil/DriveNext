package dev.bogda.drivenext.presentation.main

import android.net.Uri
import android.widget.ImageView
import dev.bogda.drivenext.R
import java.io.File

fun ImageView.showProfileImage(path: String?) {
    val imageFile = path?.let(::File)?.takeIf(File::exists)
    setImageURI(null)
    if (imageFile == null) {
        setImageResource(R.drawable.ic_profile_placeholder)
    } else {
        setImageURI(Uri.fromFile(imageFile))
    }
}
