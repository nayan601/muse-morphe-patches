package app.sanketkheni.muse.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.removeInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.sanketkheni.muse.patches.shared.Constants.COMPATIBILITY_MUSE
import app.sanketkheni.muse.patches.shared.Constants.LOG_TAG
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction

/**
 * Muse reports the country it thinks you are in, using TelephonyManager.getSimCountryIso() with a
 * fallback to getNetworkCountryIso(). Network country is the mobile network, not the exit IP, so a
 * VPN cannot change it and the app keeps claiming IN.
 *
 * This patch replaces that resolver with the constant "us".
 *
 * The class is obfuscated (LX/6Gh on 1062601612), so it is located structurally: the static method
 * taking a Context and returning a String, whose instructions call getSimCountryIso.
 */
@Suppress("unused")
val forceUsCountryPatch = patch(
    name = "Force country as US",
    description = "Replaces the SIM/network country resolver with \"us\" so region-gated " +
        "features do not see an unsupported country.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MUSE)

    fun isCountryResolver(method: Method): Boolean =
        method.returnType == "Ljava/lang/String;" &&
            method.parameterTypes.map { it.toString() } == listOf("Landroid/content/Context;") &&
            method.implementation?.instructions?.any { instruction ->
                (instruction as? ReferenceInstruction)
                    ?.reference
                    ?.toString()
                    ?.contains("getSimCountryIso") == true
            } == true

    execute {
        val targetClass = classDefByOrNull { classDef: ClassDef ->
            classDef.methods.any(::isCountryResolver)
        } ?: throw PatchException("Could not find the country resolver")

        val originalMethod = targetClass.methods.first(::isCountryResolver)
        val originalParameterTypes = originalMethod.parameterTypes.map { it.toString() }

        val method = mutableClassDefBy(targetClass).methods.first {
            it.name == originalMethod.name &&
                it.returnType == originalMethod.returnType &&
                it.parameterTypes.map { parameter -> parameter.toString() } == originalParameterTypes
        }

        val instructionCount = method.implementation!!.instructions.size
        method.removeInstructions(0, instructionCount)
        method.addInstructions(
            0,
            """
                const-string t0, "$LOG_TAG"
                const-string t1, "ForceUsCountry: returning us"
                invoke-static { t0, t1 }, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I
                const-string t0, "us"
                return-object t0
            """,
        )
    }
}
