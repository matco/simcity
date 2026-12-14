import {Ingredients} from './ingredients.js';
import {Hash} from './tools/hash.js';

export const Router = {
	SelectIngredient: function(ingredient) {
		const state = {ingredient: ingredient.id};
		const hash = Hash.Encode(state);
		if(location.hash !== hash) {
			history.pushState(state, `Simcity - ${ingredient.name}`, hash);
		}
		Ingredients.Open(ingredient.id);
	},
	Restore: function() {
		const data = Hash.Decode(location.hash);
		const ingredient = Object.hasOwn(data, 'ingredient')
			? Ingredients.GetIngredients().find(item => item.id === data.ingredient)
			: undefined;
		if(ingredient) {
			Ingredients.Open(ingredient.id);
		}
		else {
			Ingredients.Close();
		}
	}
};

window.addEventListener('hashchange', Router.Restore);
window.addEventListener('popstate', Router.Restore);
