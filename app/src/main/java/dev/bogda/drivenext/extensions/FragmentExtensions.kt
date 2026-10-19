package dev.bogda.drivenext.extensions

import androidx.fragment.app.Fragment
import dev.bogda.drivenext.DriveNextApplication
import dev.bogda.drivenext.di.AppContainer

val Fragment.appContainer: AppContainer
    get() = (requireActivity().application as DriveNextApplication).container
