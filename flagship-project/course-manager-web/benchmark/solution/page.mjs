export function validPage(body) {
  let page;
  try {
    page = JSON.parse(body);
  } catch (error) {
    if (error instanceof SyntaxError) return false;
    throw error;
  }
  return page?.total === 5000 && page.page === 1 && page.size === 10
    && Array.isArray(page.items) && page.items.length === 10
    && page.items.every((item, index) => item?.code === 'LOAD-' + String(index + 1).padStart(5, '0')
      && item.title === 'Catalog ' + (index + 1) && item.level === 'BASICS');
}
