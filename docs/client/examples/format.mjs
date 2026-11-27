export function countChoices({ response }) {
  return { choiceCount: Array.isArray(response.choices) ? response.choices.length : 0 };
}
