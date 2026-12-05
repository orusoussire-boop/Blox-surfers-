package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

object SkinIds {
    const val BLOX_RUNNER = "blox_runner"
    const val CYBER_NINJA = "cyber_ninja"
    const val GOLDEN_DOMINUS = "golden_dominus"
    const val GALAXY_DRAGON = "galaxy_dragon"
}

enum class SkinRarity(val label: String) {
    STARTER("DÉPART"),
    RARE("RARE"),
    EPIC("ÉPIQUE"),
    LEGENDARY("LÉGENDAIRE")
}

@Entity(tableName = "skins")
data class SkinEntity(
    @PrimaryKey val id: String,
    val name: String,
    val subtitle: String,
    val description: String,
    val price: Int,
    val isOwned: Boolean,
    val isEquipped: Boolean,
    val rarity: String,
    val sortOrder: Int
)

object DefaultSkinCatalog {
    val initialSkins: List<SkinEntity> = listOf(
        SkinEntity(
            id = SkinIds.BLOX_RUNNER,
            name = "Blox Runner",
            subtitle = "Streetwear Urbain",
            description = "Le look iconique : sweat néon azur, lunettes cyber et baskets ultra-rapides.",
            price = 0,
            isOwned = true,
            isEquipped = true,
            rarity = SkinRarity.STARTER.name,
            sortOrder = 0
        ),
        SkinEntity(
            id = SkinIds.CYBER_NINJA,
            name = "Cyber Ninja X",
            subtitle = "Ombre Électrique",
            description = "Armure obsidienne, visière cyan luminescente, écharpe flottante et katana dorsal.",
            price = 150,
            isOwned = false,
            isEquipped = false,
            rarity = SkinRarity.RARE.name,
            sortOrder = 1
        ),
        SkinEntity(
            id = SkinIds.GOLDEN_DOMINUS,
            name = "Roi Dominus",
            subtitle = "Édition Or 24K",
            description = "Capuche Dominus légendaire, couronne dorée, cape royale pourpre et armure d'or.",
            price = 350,
            isOwned = false,
            isEquipped = false,
            rarity = SkinRarity.EPIC.name,
            sortOrder = 2
        ),
        SkinEntity(
            id = SkinIds.GALAXY_DRAGON,
            name = "Dragon Galactique",
            subtitle = "Mythique Cosmique",
            description = "Casque cornu stellaire, ailes plasma violettes et armure nébuleuse brillante.",
            price = 600,
            isOwned = false,
            isEquipped = false,
            rarity = SkinRarity.LEGENDARY.name,
            sortOrder = 3
        )
    )
}
