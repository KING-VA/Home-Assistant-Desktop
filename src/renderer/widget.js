document.getElementById('close-widget-btn').addEventListener('click', () => {
    window.widgetAPI.close();
});

document.getElementById('tile-open-app').addEventListener('click', () => {
    window.widgetAPI.openMainWindow();
});

document.getElementById('tile-lights').addEventListener('click', () => {
    window.widgetAPI.triggerAction('lights');
    const status = document.getElementById('lights-status');
    status.textContent = status.textContent === 'On' ? 'Off' : 'On';
});

document.getElementById('tile-lock').addEventListener('click', () => {
    window.widgetAPI.triggerAction('lock');
});

document.getElementById('tile-climate').addEventListener('click', () => {
    window.widgetAPI.triggerAction('climate');
});

document.getElementById('tile-media').addEventListener('click', () => {
    window.widgetAPI.triggerAction('media');
});

document.getElementById('tile-scene').addEventListener('click', () => {
    window.widgetAPI.triggerAction('scene');
});
