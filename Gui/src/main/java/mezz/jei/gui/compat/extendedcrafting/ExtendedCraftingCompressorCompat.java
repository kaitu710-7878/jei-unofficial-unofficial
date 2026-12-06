package mezz.jei.gui.compat.extendedcrafting;

import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Compatibility helper for Extended Crafting's Quantum Compressor ({@code ICompressorRecipe}).
 * Reads the required compression input count and identifies the non-consumable catalyst slot
 * via reflection so Extended Crafting does not become a hard compile-time dependency.
 */
public final class ExtendedCraftingCompressorCompat {
	private static final String COMPRESSOR_RECIPE_CLASS = "com.blakebr0.extendedcrafting.api.crafting.ICompressorRecipe";
	private static final Access ACCESS = Access.create();

	private ExtendedCraftingCompressorCompat() {
	}

	public record CompressorRecipeData(
		long inputCount,
		@Nullable Ingredient catalyst
	) {
		public boolean isCatalystSlot(int inputSlotIndex, @Nullable ITypedIngredient<?> ingredient) {
			if (inputSlotIndex == 0) {
				return false;
			}
			if (catalyst == null || catalyst.isEmpty()) {
				return false;
			}
			if (ingredient == null) {
				return inputSlotIndex == 1;
			}
			return ingredient.getItemStack()
				.filter(stack -> !stack.isEmpty())
				.map(catalyst::test)
				.orElse(false);
		}
	}

	public static Optional<CompressorRecipeData> readCompressorRecipe(@Nullable Object recipe) {
		return ACCESS.read(recipe);
	}

	private static final class Access {
		private final @Nullable Class<?> compressorRecipeClass;
		private final @Nullable Method getInputCountMethod;
		private final @Nullable Method getCatalystMethod;

		private Access(
			@Nullable Class<?> compressorRecipeClass,
			@Nullable Method getInputCountMethod,
			@Nullable Method getCatalystMethod
		) {
			this.compressorRecipeClass = compressorRecipeClass;
			this.getInputCountMethod = getInputCountMethod;
			this.getCatalystMethod = getCatalystMethod;
		}

		private static Access create() {
			try {
				Class<?> clazz = Class.forName(COMPRESSOR_RECIPE_CLASS);
				Method getInputCount = clazz.getMethod("getInputCount");
				Method getCatalyst = clazz.getMethod("getCatalyst");
				return new Access(clazz, getInputCount, getCatalyst);
			} catch (ClassNotFoundException | NoSuchMethodException | LinkageError ignored) {
				return new Access(null, null, null);
			}
		}

		private Optional<CompressorRecipeData> read(@Nullable Object recipe) {
			if (recipe == null || compressorRecipeClass == null || getInputCountMethod == null || getCatalystMethod == null) {
				return Optional.empty();
			}
			if (!compressorRecipeClass.isInstance(recipe)) {
				return Optional.empty();
			}
			try {
				Object countObj = getInputCountMethod.invoke(recipe);
				long inputCount = countObj instanceof Number num ? Math.max(1L, num.longValue()) : 1L;
				Object catalystObj = getCatalystMethod.invoke(recipe);
				Ingredient catalyst = catalystObj instanceof Ingredient ing ? ing : null;
				return Optional.of(new CompressorRecipeData(inputCount, catalyst));
			} catch (ReflectiveOperationException | RuntimeException ignored) {
				return Optional.empty();
			}
		}
	}
}
