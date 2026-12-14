package com.kawaiieye.dreamcraft

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.CRC32
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

object Exporter {
    private fun nums(v: List<Number>) = JSONArray().apply { v.forEach { put(it) } }
    private fun manifest(name: String, desc: String, header: String, module: String, type: String) = JSONObject()
        .put("format_version", 2)
        .put("header", JSONObject().put("name", name).put("description", desc).put("uuid", header)
            .put("version", nums(listOf(0, 1, 2))).put("min_engine_version", nums(listOf(1, 21, 0))))
        .put("modules", JSONArray().put(JSONObject().put("type", type).put("uuid", module).put("version", nums(listOf(0, 1, 2)))))
        .toString(2)

    private fun geometry(p: MobProject): String {
        val bones = JSONArray()
        p.bones.forEach { b ->
            val bone = JSONObject().put("name", b.name).put("pivot", nums(b.pivot))
            b.parent?.let { bone.put("parent", it) }
            if (b.cubes.isNotEmpty()) bone.put("cubes", JSONArray().apply {
                b.cubes.forEach { c -> put(JSONObject().put("origin", nums(c.origin)).put("size", nums(c.size)).put("uv", nums(c.uv))) }
            })
            bones.put(bone)
        }
        return JSONObject().put("format_version", "1.12.0").put("minecraft:geometry", JSONArray().put(
            JSONObject().put("description", JSONObject()
                .put("identifier", "geometry.dreamcraft.starter_pup")
                .put("texture_width", 64).put("texture_height", 64)
                .put("visible_bounds_width", 3).put("visible_bounds_height", 3).put("visible_bounds_offset", nums(listOf(0, 1, 0))))
                .put("bones", bones))).toString(2)
    }

    private fun texturePng(): ByteArray {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(245, 240, 230))
        for (x in 0 until 64) for (y in 0 until 64)
            if ((x + y) % 9 == 0) bmp.setPixel(x, y, Color.rgb(210, 195, 175))
        // simple eyes/nose marks on head UV area
        listOf(2 to 28, 5 to 28).forEach { (x, y) -> bmp.setPixel(x, y, Color.rgb(40, 25, 15)) }
        val out = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.PNG, 100, out); return out.toByteArray()
    }

    private val behaviorEntity = """
    {"format_version":"1.21.0","minecraft:entity":{"description":{"identifier":"dreamcraft:starter_pup","is_spawnable":true,"is_summonable":true,"is_experimental":false},
    "components":{"minecraft:type_family":{"family":["dreamcraft","pup","mob"]},
    "minecraft:collision_box":{"width":0.7,"height":1.1},"minecraft:health":{"value":20,"max":20},
    "minecraft:movement":{"value":0.25},"minecraft:navigation.walk":{"can_path_over_water":true},
    "minecraft:movement.basic":{},"minecraft:jump.static":{},
    "minecraft:behavior.random_stroll":{"priority":6,"speed_multiplier":1.0},
    "minecraft:behavior.look_at_player":{"priority":7,"look_distance":8.0},
    "minecraft:behavior.random_look_around":{"priority":8},
    "minecraft:nameable":{},"minecraft:physics":{},"minecraft:pushable":{"is_pushable":true,"is_pushable_by_piston":true}}}}
    """.trimIndent()

    private val clientEntity = """
    {"format_version":"1.10.0","minecraft:client_entity":{"description":{"identifier":"dreamcraft:starter_pup",
    "materials":{"default":"entity_alphatest"},"textures":{"default":"textures/entity/starter_pup"},
    "geometry":{"default":"geometry.dreamcraft.starter_pup"},
    "animations":{"idle":"animation.dreamcraft.starter_pup.idle","walk":"animation.dreamcraft.starter_pup.walk"},
    "scripts":{"animate":[{"walk":"query.modified_move_speed > 0.1"},"idle"]},
    "render_controllers":["controller.render.dreamcraft.starter_pup"],
    "spawn_egg":{"base_color":"#f5f0e6","overlay_color":"#6b4a2f"}}}}
    """.trimIndent()

    private val renderController = """
    {"format_version":"1.8.0","render_controllers":{"controller.render.dreamcraft.starter_pup":
    {"geometry":"Geometry.default","materials":[{"*":"Material.default"}],"textures":["Texture.default"]}}}
    """.trimIndent()

    private val animations = """
    {"format_version":"1.8.0","animations":{
    "animation.dreamcraft.starter_pup.idle":{"loop":true,"animation_length":2.0,"bones":{
      "body":{"position":[0,"math.sin(query.anim_time*180)*0.3",0]},
      "tail":{"rotation":[0,"math.sin(query.anim_time*360)*18",0]}}},
    "animation.dreamcraft.starter_pup.walk":{"loop":true,"animation_length":0.8,"bones":{
      "leg_front_left":{"rotation":["math.sin(query.anim_time*450)*35",0,0]},
      "leg_back_right":{"rotation":["math.sin(query.anim_time*450)*35",0,0]},
      "leg_front_right":{"rotation":["math.sin(query.anim_time*450+180)*35",0,0]},
      "leg_back_left":{"rotation":["math.sin(query.anim_time*450+180)*35",0,0]},
      "tail":{"rotation":[0,"math.sin(query.anim_time*450)*24",0]}}}}}
    """.trimIndent()

    fun exportMcaddon(context: Context, project: MobProject = StarterQuadruped.project): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "dreamcraft-starter-pup.mcaddon")
        val bp = mapOf(
            "manifest.json" to manifest("DreamCraft Starter Pup BP", "DreamCraft mob behavior", "a1b2c3d4-1111-4111-8111-111111111111", "a1b2c3d4-2222-4222-8222-222222222222", "data").toByteArray(),
            "entities/starter_pup.json" to behaviorEntity.toByteArray()
        )
        val rp = mapOf(
            "manifest.json" to manifest("DreamCraft Starter Pup RP", "DreamCraft mob resources", "a1b2c3d4-3333-4333-8333-333333333333", "a1b2c3d4-4444-4444-8444-444444444444", "resources").toByteArray(),
            "entity/starter_pup.entity.json" to clientEntity.toByteArray(),
            "models/entity/starter_pup.geo.json" to geometry(project).toByteArray(),
            "render_controllers/starter_pup.render_controllers.json" to renderController.toByteArray(),
            "animations/starter_pup.animation.json" to animations.toByteArray(),
            "textures/entity/starter_pup.png" to texturePng(),
            "texts/en_US.lang" to "entity.dreamcraft:starter_pup.name=Starter Pup\n".toByteArray()
        )
        // STORED entries with preset size+CRC: no data descriptors.
        // Minecraft importer rejects Java streamed DEFLATED zips ("not a valid zip archive").
        fun writeStored(zip: ZipOutputStream, path: String, bytes: ByteArray) {
            val crc = CRC32().apply { update(bytes) }
            val entry = ZipEntry(path).apply {
                method = ZipEntry.STORED; size = bytes.size.toLong(); compressedSize = bytes.size.toLong(); this.crc = crc.value
            }
            zip.putNextEntry(entry); zip.write(bytes); zip.closeEntry()
        }
        fun pack(files: Map<String, ByteArray>): ByteArray {
            val out = ByteArrayOutputStream(); ZipOutputStream(out).use { zip ->
                files.forEach { (path, bytes) -> writeStored(zip, path, bytes) }
                zip.finish(); zip.flush()
            }; return out.toByteArray()
        }
        val bpBytes = pack(bp); val rpBytes = pack(rp)
        file.outputStream().buffered().use { raw ->
            ZipOutputStream(raw).use { zip ->
                writeStored(zip, "dreamcraft-starter-pup-bp.mcpack", bpBytes)
                writeStored(zip, "dreamcraft-starter-pup-rp.mcpack", rpBytes)
                zip.finish(); zip.flush()
            }
            raw.flush()
        }
        // Self-verify before handing to Minecraft: reopen outer + nested packs, read every entry (CRC check).
        ZipFile(file).use { outer ->
            val names = outer.entries().toList().map { it.name }
            require(names == listOf("dreamcraft-starter-pup-bp.mcpack", "dreamcraft-starter-pup-rp.mcpack")) { "bad mcaddon entries $names" }
            names.forEach { name ->
                val bytes = outer.getInputStream(outer.getEntry(name)).use { it.readBytes() }
                val tmp = File(dir, name); tmp.writeBytes(bytes)
                ZipFile(tmp).use { inner ->
                    inner.entries().toList().forEach { e -> inner.getInputStream(e).use { it.readBytes() } }
                    require(inner.getEntry("manifest.json") != null) { "missing manifest in $name" }
                }
                tmp.delete()
            }
        }
        require(file.length() > 0) { "empty mcaddon" }
        return file
    }
}
