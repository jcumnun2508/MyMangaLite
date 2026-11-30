package com.mymangalite.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.mymangalite.AppContainer
import com.mymangalite.MyMangaLiteApp

/** Da acceso al AppContainer desde el initializer de un ViewModel (ahí no hay Context). */
fun CreationExtras.container(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MyMangaLiteApp).container
