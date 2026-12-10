package com.nick.rachao

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import com.nick.rachao.data.Armazenamento
import com.nick.rachao.data.FonteDeQuadras
import com.nick.rachao.data.RachaoRepositorio

/**
 * Cria uma única instância do repositório para o app inteiro (injeção de dependência manual).
 * Os ViewModels recebem o repositório pelo construtor.
 */
class RachaoApplication : Application() {

    val repositorio: RachaoRepositorio by lazy {
        val prefs = getSharedPreferences(ARQUIVO_PREFS, Context.MODE_PRIVATE)
        RachaoRepositorio(
            fonte = FonteDeQuadras {
                assets.open(ARQUIVO_QUADRAS).bufferedReader().use { it.readText() }
            },
            armazenamento = object : Armazenamento {
                override fun ler(): String? = prefs.getString(CHAVE_USUARIO, null)
                override fun gravar(valor: String) {
                    prefs.edit { putString(CHAVE_USUARIO, valor) }
                }
            }
        )
    }

    private companion object {
        const val ARQUIVO_PREFS = "rachao_prefs"
        const val CHAVE_USUARIO = "dados_usuario_json"
        const val ARQUIVO_QUADRAS = "quadras.json"
    }
}
