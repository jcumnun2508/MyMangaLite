package com.mymangalite

import android.app.Application
import android.content.Context
import com.mymangalite.data.db.CategoriaDao
import com.mymangalite.data.db.MyMangaDbHelper
import com.mymangalite.data.db.ObraDao
import com.mymangalite.data.repository.CategoriaRepositorySqlite
import com.mymangalite.data.repository.ObraRepositorySqlite
import com.mymangalite.data.source.LocalSource
import com.mymangalite.data.source.PortadasArchivo
import com.mymangalite.domain.repository.CategoriaRepository
import com.mymangalite.domain.repository.ObraRepository
import com.mymangalite.domain.source.Portadas
import com.mymangalite.domain.usecase.GestionarPortada
import com.mymangalite.domain.usecase.ImportarObras
import com.mymangalite.domain.usecase.QuitarObras

/**
 * Clase Application: Android la crea una sola vez, antes que cualquier pantalla.
 * Se registra en el AndroidManifest con android:name=".MyMangaLiteApp".
 */
class MyMangaLiteApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/**
 * Inyección de dependencias a mano: aquí se crea cada pieza una vez y se le pasan las que necesita.
 * Hay un único MyMangaDbHelper para toda la app (abrir la BD desde varios helpers a la vez da errores).
 * Crearlo no abre el fichero: SQLite lo abre la primera vez que un repositorio lo usa, ya en segundo plano.
 */
class AppContainer(context: Context) {
    private val dbHelper = MyMangaDbHelper(context)
    private val portadas: Portadas = PortadasArchivo(context)

    val obras: ObraRepository = ObraRepositorySqlite(ObraDao(dbHelper), dbHelper)
    val categorias: CategoriaRepository = CategoriaRepositorySqlite(CategoriaDao(dbHelper), dbHelper)

    val importarObras = ImportarObras(LocalSource(context), obras, portadas)
    val gestionarPortada = GestionarPortada(obras, portadas)
    val quitarObras = QuitarObras(obras, portadas)
}
