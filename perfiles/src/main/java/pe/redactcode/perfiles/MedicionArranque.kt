package pe.redactcode.perfiles

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MedicionArranque {
    @get:Rule
    val reglaMedicion = MacrobenchmarkRule()

    private val paqueteObjetivo = "pe.redactcode.aplicacion"

    @Test
    fun arranqueSinCompilacion() = medirArranque(CompilationMode.None())

    @Test
    fun arranqueConPerfil() = medirArranque(
        CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.Require),
    )

    private fun medirArranque(modoCompilacion: CompilationMode) {
        reglaMedicion.measureRepeated(
            packageName = paqueteObjetivo,
            metrics = listOf(StartupTimingMetric()),
            compilationMode = modoCompilacion,
            iterations = 10,
            startupMode = StartupMode.COLD,
            setupBlock = {
                pressHome()
            }
        ) {
            startActivityAndWait()
            device.wait(Until.hasObject(By.pkg(paqueteObjetivo).depth(0)), 5_000)
            device.waitForIdle()
        }
    }
}
