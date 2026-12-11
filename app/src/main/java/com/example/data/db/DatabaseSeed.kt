package com.example.data.db

object DatabaseSeed {
    suspend fun ensureSeeded(dao: BideLagunDao) {
        if (dao.getPurplePointCount() > 0) return

        dao.insertPurplePoints(
            listOf(
                PurplePointEntity(
                    code = "PM-IND-01",
                    name = "Carpa Punto Morado Central",
                    zoneType = "punto_morado",
                    location = "Plaza Indautxu · Guardia Nocturna",
                    distanceMeters = 180,
                    is24h = true,
                    statusLabel = "Patrulla + Psicóloga en guardia",
                    ambientDb = 53
                ),
                PurplePointEntity(
                    code = "PM-TXO-02",
                    name = "Nodo Comercio / Txosna Segura",
                    zoneType = "comercio_seguro",
                    location = "Recinto Ferial Arenal · Sector B",
                    distanceMeters = 420,
                    is24h = true,
                    statusLabel = "Acompañamiento < 2 min",
                    ambientDb = 58
                ),
                PurplePointEntity(
                    code = "PM-MET-03",
                    name = "Punto Seguro Metro Casco Viejo",
                    zoneType = "ruta_iluminada",
                    location = "Acceso Unamuno · Videovigilado 112",
                    distanceMeters = 640,
                    is24h = true,
                    statusLabel = "Interfono directo 112 activo",
                    ambientDb = 49
                ),
                PurplePointEntity(
                    code = "PM-CAM-04",
                    name = "Corredor Seguro Campus",
                    zoneType = "ruta_iluminada",
                    location = "Alameda Urquijo · Iluminación LED",
                    distanceMeters = 890,
                    is24h = false,
                    statusLabel = "Ronda preventiva 22:00 - 06:00",
                    ambientDb = 45
                )
            )
        )
    }
}
