package ua.kpi.comsys.polyglot.kotlin

import ua.kpi.comsys.polyglot.java.JavaProductRepository

/**
 * Extension-функція для Java-класу. З Java викликається як статичний метод згенерованого
 * класу `ProductRepositoryExtensionsKt`: `ProductRepositoryExtensionsKt.storeHeader(repo)`.
 */
fun JavaProductRepository.storeHeader(): String = "<< STORE: ${getStoreLocation()} >>"
