package com.mnz.navaride.app

import com.mnz.navaride.core.coroutine.AppDispatchers

/**
 * Manual DI container. Holds app-level singletons.
 * Avoids DI framework overhead until real complexity justifies it (see ADR-005).
 */
class AppContainer {
    val dispatchers = AppDispatchers()
    // Repository implementations will be added in Phase 5
}
