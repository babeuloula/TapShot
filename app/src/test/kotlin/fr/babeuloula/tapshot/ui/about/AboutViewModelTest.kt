package fr.babeuloula.tapshot.ui.about

import fr.babeuloula.tapshot.AppInfo
import fr.babeuloula.tapshot.DeveloperOptions
import org.junit.Assert.assertEquals
import org.junit.Test

class AboutViewModelTest {
    @Test
    fun `shows the installed version, the repository and the developer tools of the build`() {
        val viewModel =
            AboutViewModel(
                AppInfo(version = "1.2.3"),
                DeveloperOptions(signalGraph = true, developerTools = "tools.Activity"),
            )

        assertEquals(
            AboutUiState(
                version = "1.2.3",
                repository = "https://github.com/babeuloula/TapShot",
                developerTools = "tools.Activity",
            ),
            viewModel.uiState,
        )
    }
}
