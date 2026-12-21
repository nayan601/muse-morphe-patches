package app.sanketkheni.muse.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.removeInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.sanketkheni.muse.patches.shared.Constants.COMPATIBILITY_MUSE
import app.sanketkheni.muse.patches.shared.Constants.LOG_TAG
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val CONTROLLER =
    "Lcom/facebook/aura/partners/wearables/glassesconnect/GlassesCommsFeatureController;"

private val FEATURE_STATE_NAMES = setOf(
    "LOADING",
    "HIDDEN",
    "UNAVAILABLE",
    "NOT_SET_UP",
    "SET_UP",
)

/**
 * Muse decides whether its glasses-connect feature is offerable and hides the whole thing when the
 * answer is UNAVAILABLE. The state is an enum returned by
 * GlassesCommsFeatureController.A02(LX/2Sm;)Ljava/lang/Enum; with the constants
 * LOADING, HIDDEN, UNAVAILABLE, NOT_SET_UP and SET_UP.
 *
 * This patch makes that method return NOT_SET_UP, so the UI offers setup instead of hiding the
 * feature, independently of the wearables connector catalog entry.
 *
 * Both the enum class name and its field names can be obfuscated. The class is found by the
 * constant names passed to the enum constructor in its static initializer, and the NOT_SET_UP
 * constant is resolved from the field that the same initializer stores it into. Builds that keep
 * the field name are handled by a direct field lookup instead.
 */
@Suppress("unused")
val forceGlassesAssistantPatch = patch(
    name = "Force glasses connect as offered",
    description = "Makes the glasses feature report NOT_SET_UP instead of hidden or unavailable, " +
        "so the setup flow can be started outside the US beta.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MUSE)

    fun ClassDef.hasFeatureStateConstants(): Boolean {
        if (superclass != "Ljava/lang/Enum;") return false

        val clinit = methods.firstOrNull { it.name == "<clinit>" } ?: return false
        val constantNames = clinit.implementation?.instructions?.mapNotNull { instruction ->
            val reference = (instruction as? ReferenceInstruction)?.reference as? StringReference
            reference?.string
        }?.toSet() ?: return false

        return constantNames.containsAll(FEATURE_STATE_NAMES)
    }

    fun resolveNotSetUpField(enumClass: ClassDef): Pair<String, String> {
        enumClass.fields.firstOrNull { it.name == "NOT_SET_UP" }?.let { field ->
            return field.name to field.type
        }

        // R8 can rename the enum constant fields (for example to A04). In the static initializer the
        // NOT_SET_UP name is still passed as a string constant immediately before that field is set.
        val clinit = enumClass.methods.firstOrNull { it.name == "<clinit>" }
            ?: throw PatchException("Glasses feature state enum has no static initializer")

        val instructions = clinit.implementation?.instructions
            ?: throw PatchException("Glasses feature state enum initializer has no code")

        var sawNotSetUpName = false
        for (instruction in instructions) {
            val reference = (instruction as? ReferenceInstruction)?.reference
            if (reference is StringReference && reference.string == "NOT_SET_UP") {
                sawNotSetUpName = true
                continue
            }
            if (!sawNotSetUpName) continue
            if (instruction.opcode != Opcode.SPUT_OBJECT) continue
            if (reference is FieldReference && reference.definingClass == enumClass.type) {
                val field = enumClass.fields.firstOrNull {
                    it.name == reference.name && it.type == reference.type
                } ?: throw PatchException("NOT_SET_UP enum field is missing")
                return field.name to field.type
            }
        }

        throw PatchException("Could not find the NOT_SET_UP enum constant")
    }

    execute {
        val enumClass = classDefByOrNull { classDef: ClassDef ->
            classDef.hasFeatureStateConstants()
        } ?: classDefByOrNull { classDef: ClassDef ->
            classDef.superclass == "Ljava/lang/Enum;" &&
                classDef.fields.any { field -> field.name == "NOT_SET_UP" }
        } ?: throw PatchException("Could not find the glasses feature state enum")

        val (notSetUpFieldName, notSetUpFieldType) = resolveNotSetUpField(enumClass)

        val method = mutableClassDefBy(CONTROLLER).methods.firstOrNull { candidate ->
            candidate.parameterTypes.size == 1 &&
                (candidate.returnType == "Ljava/lang/Enum;" || candidate.returnType == enumClass.type)
        } ?: throw PatchException("Could not find the glasses state method")

        val instructionCount = method.implementation!!.instructions.size
        method.removeInstructions(0, instructionCount)
        method.addInstructions(
            0,
            """
                const-string t0, "$LOG_TAG"
                const-string t1, "ForceGlasses: returning NOT_SET_UP"
                invoke-static { t0, t1 }, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I
                sget-object t0, ${enumClass.type}->$notSetUpFieldName:$notSetUpFieldType
                return-object t0
            """,
        )
    }
}
