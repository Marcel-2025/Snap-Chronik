function changeLibrary(libraries, id, root) {
  if (!root) return null;
  const library = (libraries || []).find((item) => item.id === id);
  if (!library) return null;
  return { ...library, root };
}

module.exports = { changeLibrary };
