package app.borrowedlight.codes

/**
 * Developer redeem codes. Only salted SHA-256 digests live here, so the codes themselves
 * never ship in the app or the repository. Each code gives [HINTS_PER_CODE] hints once
 * per install.
 */
object HintCodes {
    const val HINTS_PER_CODE = 100
    const val LENGTH = 9
    private const val SALT = "borrowed-light/hints/"

    private val digests = setOf(
        "540c58b19102c69e2d3e1013184b1811d7e90521e7453601b32a1fdb3a0eb784",
        "5779b462a396d449836e2f1af837855566bea0c30946fa2deb907dfdb40ce22c",
        "d71a84d74f56a1d9555ab77f02b8537ba6373fd29afc2470d6db27e5d8f1e810",
        "86785f5577171dd09cd66067521894b1d4e73eddc4f7e75fa547c914f87e454d",
        "c221b0ccce6e1dcbbf72b907239a2c7e328ef8bddc0378c53c18d30eb1aad2d2",
        "0248b7c7db8f19e20d0917f8507a7049c092bd09774d20765d092ac6eb6b78ac",
        "5557cf386ac2139b3a0ce5e2bc7d4af2cc4b3582d6e0f5f19e74a3eb642fd394",
        "99e3b22925063345ecf0b753b0a5ef0a2870fe81a598a6382dea41f41d2baefe",
        "e21ae6c9c10adf5aa92fffe769d2aba9893544829055806296d8d0b744f950c6",
        "012d28b0a9f1ab2afc10aecd557c1f4e0c26ac4d11a0dfc125b55fceb795fcfc",
    )

    /** Upper case, with spaces and dashes removed, so "abcd-efg hi" still works. */
    fun normalize(input: String): String =
        input.filter { it.isLetterOrDigit() }.uppercase()

    /** The digest that identifies [code] if it is valid, otherwise null. */
    fun check(input: String): String? {
        val code = normalize(input)
        if (code.length != LENGTH) return null
        val digest = Sha256.hex(SALT + code)
        return digest.takeIf { it in digests }
    }
}
