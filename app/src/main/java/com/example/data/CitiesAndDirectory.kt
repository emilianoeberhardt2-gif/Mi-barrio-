package com.example.data

const val BOOTSTRAPPED_ADMIN_EMAIL = "emilianoeberhardt2@gmail.com"

fun isVerifiedAdmin(email: String?, isEmailVerified: Boolean): Boolean {
    return isEmailVerified && email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true
}

data class CityConfig(
    val id: String,
    val name: String,
    val province: String,
    val lat: Double,
    val lng: Double,
    val neighborhoods: List<String>
)

data class CivicServicePlace(
    val id: String,
    val cityId: String,
    val name: String,
    val category: String, // HOSPITAL, HEALTH_CENTER, PHARMACY, FIRE, CIVIL_DEFENSE, POLICE, ATM, FUEL, MUNICIPAL, RECYCLING, PLAZA, FREE_WIFI
    val address: String,
    val hours: String,
    val phone: String?,
    val lat: Double,
    val lng: Double,
    val note: String = ""
)

data class TransportInfoItem(
    val cityId: String,
    val title: String,
    val category: String,
    val description: String,
    val sourceName: String
)

object ArgentinaCities {
    val all: List<CityConfig> = listOf(
        CityConfig(
            id = "cordoba_capital",
            name = "Córdoba Capital",
            province = "Córdoba",
            lat = -31.4201,
            lng = -64.1888,
            neighborhoods = listOf(
                "Nueva Córdoba", "Centro", "General Paz", "Alta Córdoba", "Güemes",
                "Alberdi", "Cerro de las Rosas", "Cofico", "Observatorio", "Argüello",
                "San Vicente", "Barrio Jardín", "Urca", "Crisol", "Villa El Libertador"
            )
        ),
        CityConfig(
            id = "colonia_caroya",
            name = "Colonia Caroya",
            province = "Córdoba",
            lat = -31.0222,
            lng = -64.0725,
            neighborhoods = listOf(
                "Centro", "Lote XV", "Puesto Viejo", "Tronco Pozo", "Malabrigo", "Santa Teresa"
            )
        ),
        CityConfig(
            id = "jesus_maria",
            name = "Jesús María",
            province = "Córdoba",
            lat = -30.9815,
            lng = -64.0942,
            neighborhoods = listOf(
                "Centro", "Norte", "Costanera", "Agua Mansa", "La Florida", "Latinoamérica"
            )
        ),
        CityConfig(
            id = "villa_carlos_paz",
            name = "Villa Carlos Paz",
            province = "Córdoba",
            lat = -31.4241,
            lng = -64.4978,
            neighborhoods = listOf(
                "Centro", "Villa Domínguez", "La Quinta", "Costa Azul", "Playas de Oro", "Sol y Río"
            )
        ),
        CityConfig(
            id = "alta_gracia",
            name = "Alta Gracia",
            province = "Córdoba",
            lat = -31.6529,
            lng = -64.4283,
            neighborhoods = listOf(
                "Centro", "El Crucero", "Cámara", "Parque Casino", "Liniers", "Sur"
            )
        ),
        CityConfig(
            id = "rosario",
            name = "Rosario",
            province = "Santa Fe",
            lat = -32.9442,
            lng = -60.6505,
            neighborhoods = listOf("Centro", "Pichincha", "Abasto", "Echesortu", "Fisherton")
        ),
        CityConfig(
            id = "mendoza",
            name = "Mendoza",
            province = "Mendoza",
            lat = -32.8895,
            lng = -68.8458,
            neighborhoods = listOf("Ciudad", "Quinta Sección", "Sexta Sección", "Godoy Cruz", "Guaymallén")
        ),
        CityConfig(
            id = "buenos_aires",
            name = "Buenos Aires",
            province = "CABA",
            lat = -34.6037,
            lng = -58.3816,
            neighborhoods = listOf("Palermo", "Belgrano", "Caballito", "Almagro", "Recoleta")
        )
    )

    fun findById(id: String): CityConfig = all.firstOrNull { it.id == id } ?: all.first()
}

object VerifiedDirectory {
    val emergencyNumbers = listOf(
        Triple("Policía", "911", "Emergencias de seguridad 24 hs"),
        Triple("Emergencias Médicas", "107", "Atención médica urgente"),
        Triple("Bomberos", "100", "Incendios y rescates"),
        Triple("Defensa Civil", "103", "Tormentas, árboles caídos y riesgos")
    )

    val places: List<CivicServicePlace> = listOf(
        // Córdoba Capital — verified real public landmarks, hospitals & civic services
        CivicServicePlace("cba_h_urg", "cordoba_capital", "Hospital Municipal de Urgencias", "HOSPITAL", "Catamarca 441, Centro", "Guardia 24 hs", "03514276200", -31.4149, -64.1794),
        CivicServicePlace("cba_h_cba", "cordoba_capital", "Hospital Córdoba", "HOSPITAL", "Av. Patria 656, General Paz", "Guardia 24 hs", "03514349000", -31.4094, -64.1670),
        CivicServicePlace("cba_h_mis", "cordoba_capital", "Hospital Nuestra Señora de la Misericordia", "HOSPITAL", "Belgrano 1500, Güemes", "Guardia 24 hs", null, -31.4309, -64.1973),
        CivicServicePlace("cba_h_cli", "cordoba_capital", "Hospital Nacional de Clínicas", "HOSPITAL", "Santa Rosa 1564, Alberdi", "Guardia y consultorios", null, -31.4071, -64.2054),
        CivicServicePlace("cba_muni_pal", "cordoba_capital", "Palacio Municipal 6 de Julio", "MUNICIPAL", "Marcelo T. de Alvear 120, Centro", "Lun a Vie 8:00 a 14:00", "08008880404", -31.4176, -64.1920),
        CivicServicePlace("cba_cpc_nvc", "cordoba_capital", "CPC Centro América / Atención Vecinal", "MUNICIPAL", "Av. Juan B. Justo 4350", "Lun a Vie 8:00 a 14:00", null, -31.3779, -64.1774),
        CivicServicePlace("cba_plaza_sm", "cordoba_capital", "Plaza San Martín", "PLAZA", "Independencia y 27 de Abril, Centro", "Abierta 24 hs", null, -31.4167, -64.1836),
        CivicServicePlace("cba_parque_sarm", "cordoba_capital", "Parque Sarmiento", "PLAZA", "Av. Deodoro Roca, Nueva Córdoba", "Abierto 24 hs", null, -31.4295, -64.1765),
        CivicServicePlace("cba_buen_pastor", "cordoba_capital", "Paseo del Buen Pastor", "PLAZA", "Av. Hipólito Yrigoyen 325, Nueva Córdoba", "Todos los días", null, -31.4244, -64.1873),
        CivicServicePlace("cba_def_civil", "cordoba_capital", "Defensa Civil Municipalidad de Córdoba", "CIVIL_DEFENSE", "Atención telefónica permanente", "24 hs", "103", -31.4190, -64.1950),
        CivicServicePlace("cba_bomberos", "cordoba_capital", "Cuartel Central de Bomberos", "FIRE", "Mariano Moreno 250, Centro", "24 hs", "100", -31.4141, -64.1943),
        CivicServicePlace("cba_rec_centro", "cordoba_capital", "Punto Verde – Parque Sarmiento", "RECYCLING", "Sector Av. Deodoro Roca", "Verificar días y horarios en muni", null, -31.4310, -64.1795),
        CivicServicePlace("cba_wifi_plaza", "cordoba_capital", "Zona WiFi Pública – Plaza San Martín", "FREE_WIFI", "Plaza San Martín, Centro", "Libre (cobertura variable)", null, -31.4162, -64.1843),
        CivicServicePlace("cba_farm_turno", "cordoba_capital", "Farmacias de turno (Colegio Farmacéutico)", "PHARMACY", "Consultar guardia actualizada del día", "24 hs por turno", null, -31.4216, -64.1892, "Verificá farmacias de turno oficiales en el Colegio de Farmacéuticos de Córdoba."),
        CivicServicePlace("cba_policia_1", "cordoba_capital", "Policía de Córdoba – Central", "POLICE", "Av. Colón 1250, Alberdi", "24 hs", "911", -31.4088, -64.1997),

        // Jesús María & Colonia Caroya
        CivicServicePlace("jm_hosp", "jesus_maria", "Hospital Regional Vicente Agüero", "HOSPITAL", "España 121, Jesús María", "Guardia 24 hs", "03525426700", -30.9852, -64.0956),
        CivicServicePlace("jm_muni", "jesus_maria", "Municipalidad de Jesús María", "MUNICIPAL", "San Martín 527", "Lun a Vie 7:00 a 14:00", null, -30.9815, -64.0938),
        CivicServicePlace("jm_plaza", "jesus_maria", "Plaza San Martín (Jesús María)", "PLAZA", "Centro, Jesús María", "Abierta 24 hs", null, -30.9819, -64.0947),
        CivicServicePlace("cc_muni", "colonia_caroya", "Municipalidad de Colonia Caroya", "MUNICIPAL", "Av. San Martín 3899", "Lun a Vie 7:00 a 14:00", null, -31.0222, -64.0725),
        CivicServicePlace("cc_plaza", "colonia_caroya", "Plaza Nicolás Avellaneda", "PLAZA", "Av. San Martín, Colonia Caroya", "Abierta 24 hs", null, -31.0218, -64.0731),

        // Villa Carlos Paz & Alta Gracia
        CivicServicePlace("vcp_hosp", "villa_carlos_paz", "Hospital Municipal Gumersindo Sayago", "HOSPITAL", "Brasil 150, Villa Carlos Paz", "Guardia 24 hs", "03541436404", -31.4192, -64.5042),
        CivicServicePlace("vcp_muni", "villa_carlos_paz", "Municipalidad de Villa Carlos Paz", "MUNICIPAL", "Liniers 50", "Lun a Vie 7:00 a 14:00", null, -31.4227, -64.4968),
        CivicServicePlace("ag_hosp", "alta_gracia", "Hospital Regional Arturo Illia", "HOSPITAL", "Av. del Libertador 1450", "Guardia 24 hs", "03547429250", -31.6562, -64.4326),
        CivicServicePlace("ag_muni", "alta_gracia", "Municipalidad de Alta Gracia", "MUNICIPAL", "Belgrano 15", "Lun a Vie 7:00 a 14:00", null, -31.6525, -64.4281)
    )

    val transportNotes: List<TransportInfoItem> = listOf(
        TransportInfoItem(
            "cordoba_capital",
            "Red de ciclovías y bicisendas",
            "Bicisendas",
            "Córdoba cuenta con corredores de bicisendas en Av. Hipólito Yrigoyen, Ciudad Universitaria, Parque Sarmiento y costanera del Río Suquía.",
            "Referencia municipal urbana"
        ),
        TransportInfoItem(
            "cordoba_capital",
            "Colectivos urbanos (sin horarios simulados)",
            "Colectivos",
            "Mi Barrio no inventa horarios ni frecuencias en vivo. Para seguimiento GPS oficial en tiempo real, consultá la app Tu Bondi (Municipalidad de Córdoba).",
            "Nota de transparencia"
        ),
        TransportInfoItem(
            "cordoba_capital",
            "Tránsito, cortes y desvíos",
            "Tránsito",
            "Los cortes de calle reportados por vecinos o verificados por administradores aparecen en el mapa interactivo en la capa de Reportes y Obras.",
            "Comunidad Mi Barrio"
        )
    )

    fun forCity(cityId: String): List<CivicServicePlace> {
        val exact = places.filter { it.cityId == cityId }
        return exact.ifEmpty { places.filter { it.cityId == "cordoba_capital" } }
    }
}

object CategoryLabels {
    val serviceType = mapOf(
        "ELECTRICITY" to "Electricidad",
        "WATER" to "Agua",
        "GAS" to "Gas",
        "INTERNET" to "Internet",
        "PHONE" to "Telefonía",
        "ROADWORK" to "Obra / Corte",
        "FLOOD" to "Inundación",
        "RESTORED" to "Restablecido"
    )

    val alertSource = mapOf(
        "OFFICIAL" to "Oficial",
        "NEIGHBOR_REPORT" to "Reporte vecinal",
        "UNVERIFIED" to "Sin confirmar",
        "RESOLVED" to "Solucionado"
    )

    val reportCategories = listOf(
        "LIGHTING" to "Alumbrado roto",
        "WATER_LEAK" to "Pérdida de agua",
        "POWER_OUTAGE" to "Corte de luz",
        "FLOODED_STREET" to "Calle inundada",
        "GARBAGE" to "Basura acumulada",
        "FALLEN_TREE" to "Árbol caído",
        "TRAFFIC_LIGHT" to "Semáforo averiado",
        "DAMAGED_ROAD" to "Calle dañada",
        "OTHER" to "Otro problema"
    )

    val reportStatus = mapOf(
        "REPORTED" to "Reportado",
        "VERIFIED" to "Confirmado",
        "IN_PROGRESS" to "En revisión",
        "RESOLVED" to "Resuelto"
    )

    val eventCategories = listOf(
        "FAIR" to "Feria",
        "SPORTS" to "Deportes",
        "FESTIVAL" to "Festival",
        "CULTURAL" to "Cultural",
        "FREE" to "Gratuito",
        "HEALTH" to "Salud",
        "WORKSHOP" to "Taller",
        "COMMUNITY" to "Comunitario"
    )

    val lostItemCategories = listOf(
        "KEYS" to "Llaves",
        "BACKPACK" to "Mochila",
        "CLOTHING" to "Ropa",
        "DOCUMENT" to "Documento",
        "OTHER" to "Otro objeto"
    )

    val petTypes = listOf(
        "DOG" to "Perro",
        "CAT" to "Gato",
        "BIRD" to "Ave",
        "OTHER" to "Otra mascota"
    )

    val placeCategories = mapOf(
        "HOSPITAL" to "Hospital",
        "HEALTH_CENTER" to "Centro de salud",
        "PHARMACY" to "Farmacia",
        "FIRE" to "Bomberos",
        "CIVIL_DEFENSE" to "Defensa Civil",
        "POLICE" to "Policía",
        "ATM" to "Cajero",
        "FUEL" to "Estación",
        "MUNICIPAL" to "Municipal",
        "RECYCLING" to "Reciclaje",
        "PLAZA" to "Plaza / Parque",
        "FREE_WIFI" to "WiFi gratis"
    )

    fun labelOf(pairs: List<Pair<String, String>>, key: String): String =
        pairs.firstOrNull { it.first == key }?.second ?: key
}
