package com.kawaiieye.dreamcraft

/** Semantic model: meaning first, Bedrock numbers generated at export. */
data class Cube(val origin: List<Double>, val size: List<Double>, val uv: List<Int>)
data class Bone(val name: String, val parent: String? = null, val pivot: List<Double>, val cubes: List<Cube> = emptyList())
data class MobProject(val id: String, val name: String, val bones: List<Bone>)

object StarterQuadruped {
    val project = MobProject(
        id = "dreamcraft:starter_pup",
        name = "Starter Pup",
        bones = listOf(
            Bone("root", pivot = listOf(0.0, 0.0, 0.0)),
            Bone("body", "root", listOf(0.0, 12.0, 0.0),
                listOf(Cube(listOf(-4.0, 8.0, -7.0), listOf(8.0, 8.0, 14.0), listOf(0, 0)))),
            Bone("head", "body", listOf(0.0, 16.0, -7.0), listOf(
                Cube(listOf(-4.0, 12.0, -14.0), listOf(8.0, 8.0, 7.0), listOf(0, 22)),
                Cube(listOf(-2.0, 20.0, -10.0), listOf(2.0, 4.0, 2.0), listOf(30, 22)),
                Cube(listOf(0.0, 20.0, -10.0), listOf(2.0, 4.0, 2.0), listOf(38, 22)),
                Cube(listOf(-2.0, 12.0, -17.0), listOf(4.0, 3.0, 3.0), listOf(46, 22))
            )),
            Bone("tail", "body", listOf(0.0, 14.0, 7.0),
                listOf(Cube(listOf(-1.0, 13.0, 7.0), listOf(2.0, 2.0, 7.0), listOf(0, 44)))),
            Bone("leg_front_left", "body", listOf(-3.0, 8.0, -5.0),
                listOf(Cube(listOf(-4.0, 0.0, -6.0), listOf(3.0, 8.0, 3.0), listOf(16, 44)))),
            Bone("leg_front_right", "body", listOf(3.0, 8.0, -5.0),
                listOf(Cube(listOf(1.0, 0.0, -6.0), listOf(3.0, 8.0, 3.0), listOf(28, 44)))),
            Bone("leg_back_left", "body", listOf(-3.0, 8.0, 5.0),
                listOf(Cube(listOf(-4.0, 0.0, 4.0), listOf(3.0, 8.0, 3.0), listOf(40, 44)))),
            Bone("leg_back_right", "body", listOf(3.0, 8.0, 5.0),
                listOf(Cube(listOf(1.0, 0.0, 4.0), listOf(3.0, 8.0, 3.0), listOf(52, 44))))
        )
    )
}
