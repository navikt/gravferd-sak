package no.nav.gravferd.sak.common

import no.nav.familie.kontrakter.felles.jsonMapper
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import tools.jackson.core.type.TypeReference

val secureLogger: Logger = LoggerFactory.getLogger("secureLogger")

fun Any.tilMap(): Map<String, Any?> =
    jsonMapper.convertValue(
        this,
        object : TypeReference<Map<String, Any?>>() {},
    )
