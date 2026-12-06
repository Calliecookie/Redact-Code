package pe.redactcode.aplicacion.datos.asistente

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pe.redactcode.aplicacion.datos.asistente.local.MedidorMemoria
import pe.redactcode.aplicacion.datos.asistente.local.MedidorMemoriaAndroid
import pe.redactcode.aplicacion.datos.asistente.local.MotorLlamaCpp
import pe.redactcode.aplicacion.datos.asistente.local.MotorLocal
import pe.redactcode.nucleo.ide.AnalizadorEstructura
import pe.redactcode.nucleo.ide.ExtractorSimbolos

@Module
@InstallIn(SingletonComponent::class)
abstract class ModuloAsistente {
    @Binds
    abstract fun proveedorAsistente(impl: ProveedorAsistenteAnthropic): ProveedorAsistente

    @Binds
    abstract fun fabricaAsistente(impl: FabricaProveedoresAsistente): FabricaAsistente

    @Binds
    abstract fun motorLocal(impl: MotorLlamaCpp): MotorLocal

    @Binds
    abstract fun medidorMemoria(impl: MedidorMemoriaAndroid): MedidorMemoria

    companion object {
        @Provides
        fun analizadorSimbolos(): AnalizadorEstructura = ExtractorSimbolos
    }
}
