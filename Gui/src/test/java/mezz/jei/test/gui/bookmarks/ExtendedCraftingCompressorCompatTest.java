package mezz.jei.test.gui.bookmarks;

import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.gui.bookmarks.BookmarkIngredientKey;
import mezz.jei.gui.bookmarks.BookmarkItemMetadata;
import mezz.jei.gui.bookmarks.BookmarkItemType;
import mezz.jei.gui.bookmarks.chain.RecipeChainInput;
import mezz.jei.gui.compat.extendedcrafting.ExtendedCraftingCompressorCompat;
import mezz.jei.gui.tree.TreeGraph;
import mezz.jei.gui.tree.TreeMath;
import mezz.jei.gui.tree.TreeRecipeBuilder;
import mezz.jei.gui.tree.TreeSlot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ExtendedCraftingCompressorCompatTest {
	@Test
	public void compressorRecipeDataIdentifiesCatalystSlotIndex() {
		ExtendedCraftingCompressorCompat.CompressorRecipeData data =
			new ExtendedCraftingCompressorCompat.CompressorRecipeData(10000L, null);
		assertFalse(data.isCatalystSlot(0, null));
		assertFalse(data.isCatalystSlot(1, null));
	}

	@SuppressWarnings("unchecked")
	@Test
	public void recipeInfoPreservesInputAmountsAndNonConsumableFlags() {
		IRecipeCategory<Object> category = (IRecipeCategory<Object>) Proxy.newProxyInstance(
			IRecipeCategory.class.getClassLoader(),
			new Class<?>[]{IRecipeCategory.class},
			(proxy, method, args) -> null
		);
		ITypedIngredient<?> material = (ITypedIngredient<?>) Proxy.newProxyInstance(
			ITypedIngredient.class.getClassLoader(),
			new Class<?>[]{ITypedIngredient.class},
			(proxy, method, args) -> null
		);
		ITypedIngredient<?> catalyst = (ITypedIngredient<?>) Proxy.newProxyInstance(
			ITypedIngredient.class.getClassLoader(),
			new Class<?>[]{ITypedIngredient.class},
			(proxy, method, args) -> null
		);

		TreeRecipeBuilder.RecipeInfo<Object> info = new TreeRecipeBuilder.RecipeInfo<>(
			category,
			new Object(),
			ResourceLocation.fromNamespaceAndPath("extendedcrafting", "iron_singularity"),
			ResourceLocation.fromNamespaceAndPath("extendedcrafting", "compressor"),
			List.of(material, catalyst),
			List.of(10000L, 1L),
			List.of(false, true),
			List.of(),
			1L
		);

		assertEquals(10000L, info.getInputAmount(0, null));
		assertFalse(info.isInputNonConsumable(0));
		assertEquals(1L, info.getInputAmount(1, null));
		assertTrue(info.isInputNonConsumable(1));

		TreeRecipeBuilder.RecipeInfo<?> factored = info.withFactor(2L);
		assertEquals(10000L, factored.getInputAmount(0, null));
		assertTrue(factored.isInputNonConsumable(1));

		TreeRecipeBuilder.RecipeInfo<?> custom = info.withInputs(List.of(material, catalyst));
		assertEquals(10000L, custom.getInputAmount(0, null));
		assertTrue(custom.isInputNonConsumable(1));
	}

	@Test
	public void treeMathScalesCompressorMaterialAndKeepsCatalystAtOne() {
		BookmarkIngredientKey singularityKey = BookmarkIngredientKey.of("minecraft:item", "extendedcrafting:singularity_iron");
		BookmarkIngredientKey ironKey = BookmarkIngredientKey.of("minecraft:item", "minecraft:iron_ingot");
		BookmarkIngredientKey catalystKey = BookmarkIngredientKey.of("minecraft:item", "extendedcrafting:ultimate_catalyst");
		ResourceLocation categoryUid = ResourceLocation.fromNamespaceAndPath("extendedcrafting", "compressor");
		ResourceLocation recipeUid = ResourceLocation.fromNamespaceAndPath("extendedcrafting", "iron_singularity");

		BookmarkItemMetadata resultMeta = new BookmarkItemMetadata(
			1,
			BookmarkItemType.RESULT,
			1,
			1,
			BookmarkItemMetadata.CHANCE_FULL,
			categoryUid,
			recipeUid,
			Set.of(singularityKey)
		);
		BookmarkItemMetadata materialMeta = new BookmarkItemMetadata(
			1,
			BookmarkItemType.INGREDIENT,
			10000,
			1,
			BookmarkItemMetadata.CHANCE_FULL,
			categoryUid,
			recipeUid,
			Set.of(ironKey)
		);
		BookmarkItemMetadata catalystMeta = new BookmarkItemMetadata(
			1,
			BookmarkItemType.NONCONSUMABLE,
			1,
			1,
			BookmarkItemMetadata.CHANCE_FULL,
			categoryUid,
			recipeUid,
			Set.of(catalystKey)
		);

		List<RecipeChainInput> inputs = List.of(
			new RecipeChainInput(0, resultMeta, singularityKey, null),
			new RecipeChainInput(1, materialMeta, ironKey, null),
			new RecipeChainInput(2, catalystMeta, catalystKey, null)
		);

		TreeMath math = new TreeMath(inputs, Map.of());
		math.setManualAmount(singularityKey, BigInteger.valueOf(3));
		TreeGraph graph = math.calculate();

		TreeSlot root = graph.getRoots().get(0);
		assertEquals(BigInteger.valueOf(3), root.getRequestedAmount());

		TreeSlot materialSlot = graph.getChildren(root).stream()
			.filter(slot -> slot.getKey().equals(ironKey))
			.findFirst()
			.orElse(null);
		TreeSlot catalystSlot = graph.getChildren(root).stream()
			.filter(slot -> slot.getKey().equals(catalystKey))
			.findFirst()
			.orElse(null);

		assertNotNull(materialSlot);
		assertNotNull(catalystSlot);
		assertEquals(BigInteger.valueOf(30000), materialSlot.getRequestedAmount());
		assertFalse(materialSlot.isContainerItem());
		assertEquals(BigInteger.ONE, catalystSlot.getRequestedAmount());
		assertTrue(catalystSlot.isContainerItem());
	}
}
