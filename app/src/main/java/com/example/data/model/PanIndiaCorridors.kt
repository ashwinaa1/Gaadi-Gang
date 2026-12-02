package com.example.data.model

data class CorridorWaypoint(
    val name: String,
    val lat: Double,
    val lng: Double,
    val progress: Double,
)

data class PanIndiaCorridor(
    val id: String,
    val scope: RideScope,
    val originCity: String,
    val originHub: String,
    val destinationCity: String,
    val destinationHub: String,
    val distanceKm: Long,
    val durationMinutes: Long,
    val suggestedFareInr: Long,
    val waypoints: List<CorridorWaypoint>,
) {
    val title: String
        get() = if (scope == RideScope.LOCAL) {
            "$originCity • $originHub -> $destinationHub"
        } else {
            "$originCity ($originHub) -> $destinationCity ($destinationHub)"
        }
}

object PanIndiaCorridors {
    val indianCities = listOf(
        "All India",
        "Bengaluru",
        "Mumbai",
        "Delhi-NCR",
        "Pune",
        "Hyderabad",
        "Chennai",
        "Ahmedabad",
        "Jaipur",
        "Kolkata",
    )

    val safetyTags = listOf(
        "Verified Corp ID",
        "Smooth Driving",
        "On-Time Pickup",
        "Clean & AC Cabin",
        "Safe Highway Pace",
        "Respectful Commuter",
    )

    val presets: List<PanIndiaCorridor> = listOf(
        // Local Corporate City Corridors
        PanIndiaCorridor(
            id = "blr_orr",
            scope = RideScope.LOCAL,
            originCity = "Bengaluru",
            originHub = "Indiranagar 100ft Rd",
            destinationCity = "Bengaluru",
            destinationHub = "Whitefield ITPL",
            distanceKm = 18L,
            durationMinutes = 48L,
            suggestedFareInr = 120L,
            waypoints = listOf(
                CorridorWaypoint("Indiranagar 100ft Rd", 12.9784, 77.6408, 0.0),
                CorridorWaypoint("Marathahalli Bridge", 12.9591, 77.6974, 0.45),
                CorridorWaypoint("Graphite India Hub", 12.9766, 77.7186, 0.78),
                CorridorWaypoint("Whitefield ITPL", 12.9850, 77.7363, 1.0),
            ),
        ),
        PanIndiaCorridor(
            id = "blr_ecity",
            scope = RideScope.LOCAL,
            originCity = "Bengaluru",
            originHub = "Koramangala Sony Signal",
            destinationCity = "Bengaluru",
            destinationHub = "Electronic City Phase 1",
            distanceKm = 15L,
            durationMinutes = 35L,
            suggestedFareInr = 110L,
            waypoints = listOf(
                CorridorWaypoint("Koramangala Sony Signal", 12.9369, 77.6271, 0.0),
                CorridorWaypoint("Silk Board Flyover", 12.9177, 77.6238, 0.35),
                CorridorWaypoint("Hosa Road Elevated Toll", 12.8712, 77.6512, 0.72),
                CorridorWaypoint("Electronic City Phase 1", 12.8452, 77.6602, 1.0),
            ),
        ),
        PanIndiaCorridor(
            id = "mum_bkc",
            scope = RideScope.LOCAL,
            originCity = "Mumbai",
            originHub = "Powai Hiranandani",
            destinationCity = "Mumbai",
            destinationHub = "BKC Financial District",
            distanceKm = 14L,
            durationMinutes = 40L,
            suggestedFareInr = 140L,
            waypoints = listOf(
                CorridorWaypoint("Powai Hiranandani", 19.1197, 72.9051, 0.0),
                CorridorWaypoint("JVLR / Saki Naka", 19.1032, 72.8878, 0.40),
                CorridorWaypoint("Kurla West Connector", 19.0760, 72.8777, 0.75),
                CorridorWaypoint("BKC Financial District", 19.0653, 72.8682, 1.0),
            ),
        ),
        PanIndiaCorridor(
            id = "del_ggn",
            scope = RideScope.LOCAL,
            originCity = "Delhi-NCR",
            originHub = "Noida Sector 62",
            destinationCity = "Delhi-NCR",
            destinationHub = "Gurugram CyberHub",
            distanceKm = 42L,
            durationMinutes = 75L,
            suggestedFareInr = 210L,
            waypoints = listOf(
                CorridorWaypoint("Noida Sector 62", 28.6279, 77.3649, 0.0),
                CorridorWaypoint("DND Flyway Toll", 28.5714, 77.2912, 0.32),
                CorridorWaypoint("Mahipalpur NH48", 28.5459, 77.1204, 0.70),
                CorridorWaypoint("Gurugram CyberHub", 28.4950, 77.0895, 1.0),
            ),
        ),
        PanIndiaCorridor(
            id = "hyd_hitec",
            scope = RideScope.LOCAL,
            originCity = "Hyderabad",
            originHub = "Jubilee Hills Checkpost",
            destinationCity = "Hyderabad",
            destinationHub = "HITEC City Mindspace",
            distanceKm = 11L,
            durationMinutes = 30L,
            suggestedFareInr = 95L,
            waypoints = listOf(
                CorridorWaypoint("Jubilee Hills Checkpost", 17.4288, 78.4146, 0.0),
                CorridorWaypoint("Durgam Cheruvu Cable Bridge", 17.4310, 78.3879, 0.55),
                CorridorWaypoint("HITEC City Mindspace", 17.4435, 78.3772, 1.0),
            ),
        ),
        // Pan-India Intercity Express Corridors
        PanIndiaCorridor(
            id = "ic_mum_pune",
            scope = RideScope.INTERCITY,
            originCity = "Mumbai",
            originHub = "BKC / Chembur Freeway",
            destinationCity = "Pune",
            destinationHub = "Hinjewadi Phase 2",
            distanceKm = 152L,
            durationMinutes = 175L,
            suggestedFareInr = 450L,
            waypoints = listOf(
                CorridorWaypoint("Mumbai Chembur Freeway", 19.0522, 72.9005, 0.0),
                CorridorWaypoint("Khalapur Food Mall", 18.8124, 73.2856, 0.38),
                CorridorWaypoint("Lonavala Expressway Plaza", 18.7557, 73.4091, 0.62),
                CorridorWaypoint("Talegaon / Wakad", 18.6161, 73.7286, 0.85),
                CorridorWaypoint("Hinjewadi Phase 2", 18.5913, 73.7389, 1.0),
            ),
        ),
        PanIndiaCorridor(
            id = "ic_del_jai",
            scope = RideScope.INTERCITY,
            originCity = "Delhi-NCR",
            originHub = "Gurugram CyberHub",
            destinationCity = "Jaipur",
            destinationHub = "Sitapura / MI Road Hub",
            distanceKm = 258L,
            durationMinutes = 260L,
            suggestedFareInr = 680L,
            waypoints = listOf(
                CorridorWaypoint("Gurugram CyberHub", 28.4950, 77.0895, 0.0),
                CorridorWaypoint("Dharuhera NH48", 28.2089, 76.7945, 0.25),
                CorridorWaypoint("Neemrana Highway Hub", 27.9889, 76.3834, 0.50),
                CorridorWaypoint("Shahpura Rest Stop", 27.3921, 75.9598, 0.78),
                CorridorWaypoint("Jaipur MI Road Hub", 26.9124, 75.7873, 1.0),
            ),
        ),
        PanIndiaCorridor(
            id = "ic_blr_mys",
            scope = RideScope.INTERCITY,
            originCity = "Bengaluru",
            originHub = "Electronic City / NICE Rd",
            destinationCity = "Mysuru",
            destinationHub = "Hebbal Infosys Campus",
            distanceKm = 144L,
            durationMinutes = 135L,
            suggestedFareInr = 390L,
            waypoints = listOf(
                CorridorWaypoint("Bengaluru NICE Exit", 12.8852, 77.5236, 0.0),
                CorridorWaypoint("Ramanagara Expressway", 12.7150, 77.2812, 0.35),
                CorridorWaypoint("Mandya Bypass", 12.5218, 76.8951, 0.68),
                CorridorWaypoint("Mysuru Infosys Campus", 12.3578, 76.6059, 1.0),
            ),
        ),
        PanIndiaCorridor(
            id = "ic_blr_chn",
            scope = RideScope.INTERCITY,
            originCity = "Bengaluru",
            originHub = "Whitefield Hope Farm",
            destinationCity = "Chennai",
            destinationHub = "OMR Tidel Park",
            distanceKm = 345L,
            durationMinutes = 340L,
            suggestedFareInr = 850L,
            waypoints = listOf(
                CorridorWaypoint("Whitefield Hope Farm", 12.9838, 77.7521, 0.0),
                CorridorWaypoint("Krishnagiri Toll NH44", 12.5186, 78.2137, 0.30),
                CorridorWaypoint("Vellore Highway Plaza", 12.9165, 79.1325, 0.62),
                CorridorWaypoint("Sriperumbudur Industrial", 12.9675, 79.9419, 0.85),
                CorridorWaypoint("Chennai OMR Tidel Park", 12.9896, 80.2484, 1.0),
            ),
        ),
        PanIndiaCorridor(
            id = "ic_ahm_vad",
            scope = RideScope.INTERCITY,
            originCity = "Ahmedabad",
            originHub = "SG Highway Corporate Park",
            destinationCity = "Vadodara",
            destinationHub = "Alkapuri Business Hub",
            distanceKm = 112L,
            durationMinutes = 105L,
            suggestedFareInr = 320L,
            waypoints = listOf(
                CorridorWaypoint("SG Highway Corporate Park", 23.0300, 72.5070, 0.0),
                CorridorWaypoint("Nadiad NE1 Exit", 22.6916, 72.8634, 0.48),
                CorridorWaypoint("Anand Express Plaza", 22.5645, 72.9289, 0.68),
                CorridorWaypoint("Vadodara Alkapuri Hub", 22.3107, 73.1714, 1.0),
            ),
        ),
    )

    fun findWaypointsForRide(ride: CarpoolRide): List<CorridorWaypoint> {
        val matched = presets.firstOrNull {
            it.originCity.equals(ride.originCity, ignoreCase = true) &&
                it.destinationCity.equals(ride.destinationCity, ignoreCase = true) &&
                it.scope == ride.scopeEnum
        }
        return matched?.waypoints ?: listOf(
            CorridorWaypoint(ride.originHub, ride.liveLat, ride.liveLng, 0.0),
            CorridorWaypoint("${ride.originCity} Expressway Midpoint", ride.liveLat + 0.12, ride.liveLng + 0.15, 0.5),
            CorridorWaypoint(ride.destinationHub, ride.liveLat + 0.24, ride.liveLng + 0.30, 1.0),
        )
    }
}
