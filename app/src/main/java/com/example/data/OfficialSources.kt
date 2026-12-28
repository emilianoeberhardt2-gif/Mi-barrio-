package com.example.data

const val VERIFIED_SNAPSHOT_DATE = "28/12/2026"
const val SMN_OFFICIAL_URL = "https://www.smn.gob.ar"

data class OfficialUtilityChannel(
    val id: String,
    val name: String,
    val serviceCategory: String, // ELECTRICITY, WATER, GAS, REGULATOR, WEATHER
    val province: String, // "Córdoba", "CABA / GBA", "Santa Fe", "Mendoza", "Nacional"
    val coverage: String,
    val websiteUrl: String,
    val secondaryUrl: String? = null,
    val secondaryLabel: String? = null,
    val phone24h: String? = null,
    val commercialPhone: String? = null,
    val whatsappDigits: String? = null,
    val whatsappDisplay: String? = null,
    val smsNote: String? = null,
    val handle: String? = null,
    val notes: String = ""
)

data class OfficialMunicipalityChannel(
    val id: String,
    val cityId: String?,
    val name: String,
    val province: String,
    val websiteUrl: String,
    val secondaryUrl: String? = null,
    val secondaryLabel: String? = null,
    val notes: String = ""
)

data class VerifiedOfficialBulletin(
    val id: String,
    val province: String,
    val cityId: String?, // null = aplica a toda la provincia
    val statusKind: String, // SCHEDULED, WEATHER_NOTICE, HISTORICAL, INFO
    val statusLabel: String,
    val serviceLabel: String,
    val title: String,
    val zone: String,
    val schedule: String,
    val description: String,
    val sourceName: String,
    val sourceUrl: String,
    val verifiedDate: String = VERIFIED_SNAPSHOT_DATE
)

object OfficialSources {

    val utilities: List<OfficialUtilityChannel> = listOf(
        // Córdoba
        OfficialUtilityChannel(
            id = "epec_cba",
            name = "EPEC",
            serviceCategory = "ELECTRICITY",
            province = "Córdoba",
            coverage = "Provincia de Córdoba",
            websiteUrl = "https://www.epec.com.ar",
            secondaryUrl = "https://www.epec.com.ar/usuario/ingreso",
            secondaryLabel = "Oficina Virtual",
            phone24h = "08007770000",
            handle = "@EpecOficial",
            notes = "Reclamos y guardia 24 hs: 0800-777-0000."
        ),
        OfficialUtilityChannel(
            id = "aguas_cba",
            name = "Aguas Cordobesas",
            serviceCategory = "WATER",
            province = "Córdoba",
            coverage = "Córdoba Capital",
            websiteUrl = "https://www.aguascordobesas.com.ar",
            phone24h = "08008002482",
            whatsappDigits = "5493518555666",
            whatsappDisplay = "+54 9 351 8555666",
            notes = "Verificá tu unidad facturable (UF) en el portal para estado puntual."
        ),
        OfficialUtilityChannel(
            id = "ecogas_cba",
            name = "Ecogas",
            serviceCategory = "GAS",
            province = "Córdoba",
            coverage = "Córdoba, Cuyo y centro",
            websiteUrl = "https://www.ecogas.com.ar",
            phone24h = "08005556677",
            commercialPhone = "08105550427",
            whatsappDigits = "543512039300",
            whatsappDisplay = "+54 351 2039300",
            notes = "Emergencias de gas 24 hs: 0800-555-6677 · Comercial: 0810-555-0427."
        ),

        // Nacional
        OfficialUtilityChannel(
            id = "smn_ar",
            name = "Servicio Meteorológico Nacional (SMN)",
            serviceCategory = "WEATHER",
            province = "Nacional",
            coverage = "Todo el país",
            websiteUrl = SMN_OFFICIAL_URL,
            secondaryUrl = "https://www.smn.gob.ar/descarga-de-datos",
            secondaryLabel = "Datos abiertos",
            notes = "Portal oficial de alertas tempranas. No ofrece API REST pública con SLA; Mi Barrio combina telemetría Open-Meteo con acceso directo al SMN."
        ),
        OfficialUtilityChannel(
            id = "enre_ar",
            name = "ENRE (Visor AMBA)",
            serviceCategory = "REGULATOR",
            province = "CABA / GBA",
            coverage = "Regulador eléctrico AMBA",
            websiteUrl = "https://www.argentina.gob.ar/enre",
            notes = "Ente Nacional Regulador de la Electricidad y estado de cortes Edenor/Edesur."
        ),

        // CABA / GBA
        OfficialUtilityChannel(
            id = "edenor",
            name = "Edenor",
            serviceCategory = "ELECTRICITY",
            province = "CABA / GBA",
            coverage = "Norte y noroeste de CABA/GBA",
            websiteUrl = "https://www.edenor.com",
            phone24h = "08006661000",
            whatsappDigits = "5491139000000",
            whatsappDisplay = "11 3900-0000",
            smsNote = "SMS: LUZ <cuenta> al 28456"
        ),
        OfficialUtilityChannel(
            id = "edesur",
            name = "Edesur",
            serviceCategory = "ELECTRICITY",
            province = "CABA / GBA",
            coverage = "Sur de CABA/GBA",
            websiteUrl = "https://www.edesur.com.ar",
            phone24h = "08003333787",
            whatsappDigits = "5491161876995",
            whatsappDisplay = "11 6187-6995"
        ),
        OfficialUtilityChannel(
            id = "aysa",
            name = "AySA",
            serviceCategory = "WATER",
            province = "CABA / GBA",
            coverage = "CABA y partidos del GBA",
            websiteUrl = "https://www.aysa.com.ar",
            phone24h = "08003212482",
            whatsappDigits = "5491159845794",
            whatsappDisplay = "11 5984-5794"
        ),
        OfficialUtilityChannel(
            id = "metrogas",
            name = "MetroGas",
            serviceCategory = "GAS",
            province = "CABA / GBA",
            coverage = "CABA y sur del GBA",
            websiteUrl = "https://www.metrogas.com.ar",
            phone24h = "08009991050",
            commercialPhone = "08003336427",
            notes = "Emergencias 24 hs: 0800-999-1050 · Comercial: 0800-333-6427."
        ),

        // Santa Fe
        OfficialUtilityChannel(
            id = "epe_sf",
            name = "EPE Santa Fe",
            serviceCategory = "ELECTRICITY",
            province = "Santa Fe",
            coverage = "Provincia de Santa Fe",
            websiteUrl = "https://www.epe.santafe.gov.ar/oficinavirtual",
            phone24h = "08007774444",
            whatsappDigits = "5493425101000",
            whatsappDisplay = "342 5101000",
            smsNote = "SMS: LUZ <cliente> al 22215"
        ),
        OfficialUtilityChannel(
            id = "assa_sf",
            name = "Aguas Santafesinas (ASSA)",
            serviceCategory = "WATER",
            province = "Santa Fe",
            coverage = "Rosario y localidades de Santa Fe",
            websiteUrl = "https://www.aguassantafesinas.com.ar",
            phone24h = "08107772000",
            whatsappDigits = "5493416950008",
            whatsappDisplay = "341 6950008"
        ),
        OfficialUtilityChannel(
            id = "litoral_gas",
            name = "Litoral Gas",
            serviceCategory = "GAS",
            province = "Santa Fe",
            coverage = "Santa Fe y norte de Buenos Aires",
            websiteUrl = "https://www.litoralgas.com.ar",
            phone24h = "08007775427",
            notes = "Emergencias de gas 24 hs: 0800-777-5427."
        ),

        // Mendoza
        OfficialUtilityChannel(
            id = "edemsa_mz",
            name = "EDEMSA",
            serviceCategory = "ELECTRICITY",
            province = "Mendoza",
            coverage = "Provincia de Mendoza",
            websiteUrl = "https://www.edemsa.com",
            phone24h = "08003333672",
            whatsappDigits = "5492613435647",
            whatsappDisplay = "+54 9 261 343 5647",
            smsNote = "SMS: LUZ <NIC> al 29600"
        ),
        OfficialUtilityChannel(
            id = "aysam_mz",
            name = "AYSAM",
            serviceCategory = "WATER",
            province = "Mendoza",
            coverage = "Provincia de Mendoza",
            websiteUrl = "https://www.aysam.com.ar",
            phone24h = "08107772482",
            commercialPhone = "08004449900",
            whatsappDigits = "5492612162482",
            whatsappDisplay = "+54 9 261 216 2482",
            notes = "Reclamos: 0810-777-2482 · Comercial: 0800-444-9900."
        )
    )

    val municipalities: List<OfficialMunicipalityChannel> = listOf(
        OfficialMunicipalityChannel(
            id = "muni_cba",
            cityId = "cordoba_capital",
            name = "Municipalidad de Córdoba",
            province = "Córdoba",
            websiteUrl = "https://cordoba.gob.ar",
            notes = "Incluye canal oficial de WhatsApp institucional y seguimiento de servicios."
        ),
        OfficialMunicipalityChannel(
            id = "muni_jm",
            cityId = "jesus_maria",
            name = "Municipalidad de Jesús María",
            province = "Córdoba",
            websiteUrl = "https://jesusmaria.gov.ar",
            secondaryUrl = "https://www.jesusmaria.tur.ar",
            secondaryLabel = "Turismo"
        ),
        OfficialMunicipalityChannel(
            id = "muni_cc",
            cityId = "colonia_caroya",
            name = "Municipalidad de Colonia Caroya",
            province = "Córdoba",
            websiteUrl = "https://coloniacaroya.gov.ar"
        ),
        OfficialMunicipalityChannel(
            id = "muni_vcp",
            cityId = "villa_carlos_paz",
            name = "Municipalidad de Villa Carlos Paz",
            province = "Córdoba",
            websiteUrl = "https://www.villacarlospaz.gov.ar"
        ),
        OfficialMunicipalityChannel(
            id = "muni_ag",
            cityId = "alta_gracia",
            name = "Municipalidad de Alta Gracia",
            province = "Córdoba",
            websiteUrl = "https://altagracia.gob.ar"
        ),
        OfficialMunicipalityChannel(
            id = "muni_rosario",
            cityId = "rosario",
            name = "Municipalidad de Rosario",
            province = "Santa Fe",
            websiteUrl = "https://www.rosario.gob.ar"
        ),
        OfficialMunicipalityChannel(
            id = "muni_mendoza",
            cityId = "mendoza",
            name = "Ciudad de Mendoza",
            province = "Mendoza",
            websiteUrl = "https://ciudaddemendoza.gob.ar"
        ),
        OfficialMunicipalityChannel(
            id = "muni_gcba",
            cityId = "buenos_aires",
            name = "Gobierno de la Ciudad (GCBA)",
            province = "CABA",
            websiteUrl = "https://buenosaires.gob.ar"
        )
    )

    val verifiedBulletins: List<VerifiedOfficialBulletin> = listOf(
        VerifiedOfficialBulletin(
            id = "epec_cba_cap_1",
            province = "Córdoba",
            cityId = "cordoba_capital",
            statusKind = "SCHEDULED",
            statusLabel = "Corte programado",
            serviceLabel = "Electricidad · EPEC",
            title = "Mejoras en redes secundarias — Córdoba Capital",
            zone = "Jerónimo Luis de Cabrera, Rivera Indarte, Av. Juan B. Justo y Bv. Bulnes (parcial)",
            schedule = "Martes 29/12/2026 · 07:30 a 09:30",
            description = "Corte preventivo programado por EPEC (sujeto a condiciones climáticas).",
            sourceName = "EPEC / El Doce",
            sourceUrl = "https://www.epec.com.ar"
        ),
        VerifiedOfficialBulletin(
            id = "epec_cba_cap_2",
            province = "Córdoba",
            cityId = "cordoba_capital",
            statusKind = "SCHEDULED",
            statusLabel = "Corte programado",
            serviceLabel = "Electricidad · EPEC",
            title = "Mantenimiento en red primaria — Zona Rural",
            zone = "Camino a Capilla de los Remedios (parcial)",
            schedule = "Martes 29/12/2026 · 07:30 a 13:30",
            description = "Interrupción programada por mantenimiento de red primaria (sujeta al clima).",
            sourceName = "EPEC / El Periódico",
            sourceUrl = "https://www.epec.com.ar"
        ),
        VerifiedOfficialBulletin(
            id = "epec_vcp_1",
            province = "Córdoba",
            cityId = "villa_carlos_paz",
            statusKind = "SCHEDULED",
            statusLabel = "Corte programado",
            serviceLabel = "Electricidad · EPEC",
            title = "Corte programado — Villa Carlos Paz",
            zone = "Av. Libertad, San Roque, La Rioja, Maipú y Moreno",
            schedule = "Martes 29/12/2026 · 07:00 a 09:00",
            description = "Trabajos de mantenimiento programados por EPEC (sujeto a condiciones climáticas).",
            sourceName = "EPEC",
            sourceUrl = "https://www.epec.com.ar"
        ),
        VerifiedOfficialBulletin(
            id = "epec_cde_1",
            province = "Córdoba",
            cityId = null,
            statusKind = "SCHEDULED",
            statusLabel = "Corte programado",
            serviceLabel = "Electricidad · EPEC",
            title = "Corte programado — Cruz del Eje y San Marcos Sierras",
            zone = "Dique Cruz del Eje y Cooperativa de San Marcos Sierras",
            schedule = "Martes 29/12/2026 · 05:00 a 07:00",
            description = "Interrupción temprana por tareas programadas en red regional (sujeta al clima).",
            sourceName = "EPEC",
            sourceUrl = "https://www.epec.com.ar"
        ),
        VerifiedOfficialBulletin(
            id = "smn_cba_2812",
            province = "Córdoba",
            cityId = null,
            statusKind = "WEATHER_NOTICE",
            statusLabel = "Aviso clima",
            serviceLabel = "SMN Argentina",
            title = "Sin alerta inmediata hoy · Vigilar tormentas el miércoles 30/12",
            zone = "Provincia de Córdoba",
            schedule = "Verificado lunes 28/12/2026",
            description = "Sin alerta inmediata activa en Córdoba para hoy (calor ~30°C+). El pronóstico advierte posible desmejora con tormentas fuertes, ráfagas de hasta 90 km/h y probable granizo hacia el miércoles 30/12/2026.",
            sourceName = "SMN / cba24n / Data Diario",
            sourceUrl = SMN_OFFICIAL_URL
        ),
        VerifiedOfficialBulletin(
            id = "aguas_cba_info",
            province = "Córdoba",
            cityId = "cordoba_capital",
            statusKind = "INFO",
            statusLabel = "Estado verificado",
            serviceLabel = "Agua · Aguas Cordobesas",
            title = "Sin corte masivo confirmado para el 28–29/12/2026",
            zone = "Córdoba Capital (consultar UF puntual)",
            schedule = "Verificado 28/12/2026",
            description = "Últimos trabajos masivos registrados: Estación Elevadora Sur Alta (17–18/12, ~90 barrios, finalizado) y Planta Suquía DN1800 (01/12, finalizado). Para cortes puntuales ingresá tu UF en el portal oficial.",
            sourceName = "Aguas Cordobesas",
            sourceUrl = "https://www.aguascordobesas.com.ar"
        )
    )

    fun bulletinsForCity(city: CityConfig): List<VerifiedOfficialBulletin> {
        return verifiedBulletins.filter { bulletin ->
            bulletin.province.equals(city.province, ignoreCase = true) &&
                (bulletin.cityId == null || bulletin.cityId == city.id)
        }
    }

    fun utilitiesForCity(city: CityConfig, showAllCountry: Boolean): List<OfficialUtilityChannel> {
        if (showAllCountry) return utilities
        val normalizedProvince = if (city.province == "CABA") "CABA / GBA" else city.province
        return utilities.filter {
            it.province.equals(normalizedProvince, ignoreCase = true) ||
                it.province.equals("Nacional", ignoreCase = true)
        }
    }

    fun municipalitiesForCity(city: CityConfig, showAllCountry: Boolean): List<OfficialMunicipalityChannel> {
        if (showAllCountry) return municipalities
        val local = municipalities.filter { it.province.equals(city.province, ignoreCase = true) }
        return local.ifEmpty { municipalities }
    }

    fun serviceCategoryLabel(category: String): String = when (category) {
        "ELECTRICITY" -> "Electricidad"
        "WATER" -> "Agua"
        "GAS" -> "Gas"
        "REGULATOR" -> "Regulador"
        "WEATHER" -> "Clima oficial"
        else -> category
    }
}
