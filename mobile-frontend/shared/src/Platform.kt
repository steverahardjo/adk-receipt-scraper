package sjrah.saku

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
