package com.dl.lostifind.data

import java.util.UUID

data class User(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val username: String,
    val password: String,
    val initials: String,
    val securityQuestion: String = "",
    val securityAnswer: String = "",   // stored lowercase/trimmed for comparison
    val joined: Long = System.currentTimeMillis()
)

val SECURITY_QUESTIONS = listOf(
    "What was the name of your first pet?",
    "What is your mother's maiden name?",
    "What city were you born in?",
    "What was the name of your first school?",
    "What is your favorite food?"
)

data class Post(
    val id: String = UUID.randomUUID().toString(),
    val type: String,           // "lost" | "found"
    val title: String,
    val category: String,
    val description: String,
    val location: String,
    val area: String,
    val scope: String,          // "campus"|"community"|"city"|"national"|"international"
    val date: Long = System.currentTimeMillis(),
    val reporterName: String,
    val reporterInitials: String,
    val reporterId: String,
    val image: String? = null,  // "file://" path to a compressed image in internal storage
    val status: String = "active",
    val views: Int = 0,
    val latitude: Double? = null,   // set via free-text geocoding at submission time; null if it couldn't be resolved
    val longitude: Double? = null
)

data class Message(
    val id: String = UUID.randomUUID().toString(),
    val postId: String,
    val content: String,
    val senderName: String,
    val senderId: String,
    val mine: Boolean,
    val time: Long = System.currentTimeMillis()
)

data class AiMatch(
    val post: Post,
    val confidence: Int,
    val reason: String
)

val CATEGORIES = listOf(
    "Electronics", "ID / Documents", "Bags & Accessories", "Keys",
    "Books & Stationery", "Clothing", "Wallet / Money", "Pets",
    "Jewelry", "Bicycle", "Vehicle", "Other"
)

val SCOPES = listOf("campus", "community", "city", "national", "international")

val SCOPE_LABELS = mapOf(
    "campus" to "Campus/School",
    "community" to "Community",
    "city" to "City/Town",
    "national" to "National",
    "international" to "International"
)

val SEED_POSTS = listOf(
    Post(id="s1", type="lost",  title="Samsung Galaxy A54",
        category="Electronics", description="Black Samsung phone with blue-green case and cracked screen protector. Lost near reading tables on 2nd floor.",
        location="Main Library, 2nd Floor", area="Datalink Institute, Accra", scope="campus",
        reporterName="Prince A.", reporterInitials="PA", reporterId="seed1", views=24,
        date=System.currentTimeMillis()-7200000, latitude=5.5580, longitude=-0.2050),
    Post(id="s2", type="found", title="Student ID Card",
        category="ID / Documents", description="Found a student ID card near admin block entrance. Name visible on card. Please describe to claim.",
        location="Admin Block Corridor", area="Datalink Institute, Accra", scope="campus",
        reporterName="Kwesi A.", reporterInitials="KA", reporterId="seed2", views=12,
        date=System.currentTimeMillis()-1800000, latitude=5.5585, longitude=-0.2045),
    Post(id="s3", type="lost",  title="Brown Labrador Dog 'Max'",
        category="Pets", description="Our dog Max went missing. Brown Labrador, very friendly, wearing red collar with ID tag. Reward offered.",
        location="Tema Community 5", area="Tema, Greater Accra", scope="community",
        reporterName="Abena M.", reporterInitials="AM", reporterId="seed3", views=67,
        date=System.currentTimeMillis()-21600000, latitude=5.6600, longitude=-0.0090),
    Post(id="s4", type="found", title="Set of House Keys",
        category="Keys", description="Found a set of keys with small lanyard keychain on a park bench. Brought to community security post.",
        location="Independence Square", area="Accra, Ghana", scope="community",
        reporterName="Ama B.", reporterInitials="AB", reporterId="seed4", views=8,
        date=System.currentTimeMillis()-3600000, latitude=5.5484, longitude=-0.1949),
    Post(id="s5", type="lost",  title="Ghana Passport",
        category="ID / Documents", description="Lost my Ghana passport near departure gate. URGENT — travelling in 3 days. Reward offered.",
        location="Kotoka Intl Airport", area="Accra, Ghana", scope="national",
        reporterName="Kofi O.", reporterInitials="KO", reporterId="seed5", views=152,
        date=System.currentTimeMillis()-86400000, latitude=5.6052, longitude=-0.1719),
    Post(id="s6", type="found", title="Black Leather Wallet",
        category="Wallet / Money", description="Found a black leather wallet with cash and cards at the food court. Describe contents to claim.",
        location="Accra Mall Food Court", area="Accra, Ghana", scope="city",
        reporterName="Esi O.", reporterInitials="EO", reporterId="seed6", views=31,
        date=System.currentTimeMillis()-14400000, latitude=5.6234, longitude=-0.1737),
    Post(id="s7", type="lost",  title="Gold Chain Necklace",
        category="Jewelry", description="Lost a 24k gold chain necklace with small cross pendant during a wedding event. Reward offered.",
        location="Elmina Castle area", area="Cape Coast, Central Region", scope="city",
        reporterName="Adwoa S.", reporterInitials="AS", reporterId="seed7", views=89,
        date=System.currentTimeMillis()-172800000, latitude=5.0836, longitude=-1.3486),
    Post(id="s8", type="found", title="Red Mountain Bicycle",
        category="Bicycle", description="Found an unattended red mountain bicycle with broken lock near the market.",
        location="Makola Market area", area="Accra, Ghana", scope="city",
        reporterName="Yaw F.", reporterInitials="YF", reporterId="seed8", views=44,
        date=System.currentTimeMillis()-18000000, latitude=5.5480, longitude=-0.2136),
    Post(id="s9", type="lost",  title="Nigerian Driver's License",
        category="ID / Documents", description="Lost my Nigerian international driver's license at the bus terminal. Urgently needed.",
        location="Accra-Lagos Bus Terminal", area="Accra, Ghana / Lagos, Nigeria", scope="international",
        reporterName="Emeka N.", reporterInitials="EN", reporterId="seed9", views=38,
        date=System.currentTimeMillis()-43200000, latitude=5.5560, longitude=-0.2000),
    Post(id="s10",type="found", title="Child's School Bag",
        category="Bags & Accessories", description="Found a blue and red school bag with exercise books inside near the bus stop.",
        location="Nima Bus Stop", area="Accra, Ghana", scope="community",
        reporterName="Nana K.", reporterInitials="NK", reporterId="seed10", views=19,
        date=System.currentTimeMillis()-5400000, latitude=5.5820, longitude=-0.1950)
)
