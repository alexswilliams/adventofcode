package common

data class Vector2(val x: Int, val y: Int) {
    override fun toString(): String = "$x,$y"
    operator fun minus(o: Vector2): Vector2 = Vector2(x - o.x, y - o.y)
}

data class Matrix3x3(
    private val a: Int, private val b: Int, private val c: Int,
    private val d: Int, private val e: Int, private val f: Int,
    private val g: Int, private val h: Int, private val i: Int,
) {
    override fun toString(): String =
        "(\t$a\t$b\t$c\t)\n" +
                "(\t$d\t$e\t$f\t)\n" +
                "(\t$g\t$h\t$i\t)"

    // Computes T(his) x O(ther) - remember this is the transformation TO, which applies O THEN applies T.
    operator fun times(o: Matrix3x3): Matrix3x3 = Matrix3x3(
        a = a * o.a + b * o.d + c * o.g, b = a * o.b + b * o.e + c * o.h, c = a * o.c + b * o.f + c * o.i,
        d = d * o.a + e * o.d + f * o.g, e = d * o.b + e * o.e + f * o.h, f = d * o.c + e * o.f + f * o.i,
        g = g * o.a + h * o.d + i * o.g, h = g * o.b + h * o.e + i * o.h, i = g * o.c + h * o.f + i * o.i,
    )

    operator fun times(o: Vector2): Vector2 {
        return Vector2(
            x = a * o.x + b * o.y + c,
            y = d * o.x + e * o.y + f,
        )
    }

    companion object {
        val Identity3x3: Matrix3x3 = Matrix3x3(
            1, 0, 0,
            0, 1, 0,
            0, 0, 1
        )

        val Rot90Acw: Matrix3x3 = Matrix3x3(
            0, 1, 0,
            -1, 0, 0,
            0, 0, 1
        )

        val ReflectX: Matrix3x3 = Matrix3x3(
            -1, 0, 0,
            0, 1, 0,
            0, 0, 1
        )

        fun translate(x: Int, y: Int): Matrix3x3 = Matrix3x3(
            1, 0, x,
            0, 1, y,
            0, 0, 1
        )

        fun translate(o: Vector2): Matrix3x3 = translate(o.x, o.y)
    }
}
