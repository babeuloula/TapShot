// Fixture jamais compilée : imports autorisés dans :domain.
package fr.babeuloula.tapshot.domain.fixture

import fr.babeuloula.tapshot.domain.model.TapCount
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow

class AllowedDomainImports
