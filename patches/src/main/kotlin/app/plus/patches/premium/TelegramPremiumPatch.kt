// Plus Messenger Morphe patches — автор: Айфона нет
// 4PDA: https://4pda.to/forum/index.php?showuser=1696789 · Telegram: https://t.me/DroidModded

package app.plus.patches.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.smali.ExternalLabel
import app.plus.patches.shared.Constants.COMPATIBILITY_PLUS
import app.plus.patches.shared.PremiumCheckFingerprint

/**
 * Локальный премиум.
 *
 * Главная проверка статуса премиум в приложении — статический метод
 * to8.b3(TLRPC$User)Z: он возвращает true, только если у объекта User
 * флаг premium и выполняется вспомогательная проверка g3. На него
 * ссылаются все премиум-гейты (ProfileActivity, h64, l72, wie, u4a,
 * sf4, ImageReceiver, iha, i14, eka, co6 — 12 вызывающих точек): лимиты
 * премиум-функций, облачные стикеры, премиум-эмодзи, скрытие рекламы и
 * т.п.
 *
 * Перезписываем начало метода на «не null → true, null → false»: любой
 * пользователь (включая текущий аккаунт) считается премиум локально,
 * все функции премиум доступны без подписки.
 *
 * Якорь проверен непосредственно в stock-смали Plus Messenger 13.4.6.0
 * (v2.8.0): to8.smali, .method public static b3(Lorg/telegram/tgnet/TLRPC$User;)Z.
 *
 * Автор: Айфона нет (4PDA).
 */
@Suppress("unused")
val telegramPremiumPatch = bytecodePatch(
    name = "11 Premium",
    description = "Локальный премиум: центральная проверка премиум to8.b3(User) всегда возвращает true для ненулевого пользователя — все премиум-функции доступны локально без подписки.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_PLUS)

    category("Premium ⭐")

    execute {
        PremiumCheckFingerprint.methodOrNull?.apply {
            // Сохраняем оригинальное поведение для null (как в stock-коде: false),
            // для любого ненулевого пользователя — true. Остальной код метода
            // становится недостижимым.
            addInstructionsWithLabels(
                0,
                """
                    if-eqz p0, :premium_false
                    const/4 p0, 0x1
                    return p0
                    :premium_false
                    const/4 p0, 0x0
                    return p0
                """,
                ExternalLabel("premium_false", getInstruction(0)),
            )
        } ?: throw PatchException("Фингерпринт премиум-проверки to8.b3 не найден")
    }
}
