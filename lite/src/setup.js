const u = document.getElementById('u');
window.lite.getUrl().then(v => { u.value = v; });
document.getElementById('f').addEventListener('submit', async (e) => {
  e.preventDefault();
  if (!(await window.lite.saveUrl(u.value))) document.getElementById('err').textContent = 'Invalid URL';
});
