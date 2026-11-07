'use strict';
(() => {
    document.addEventListener('error', event => {
        if (event.target.matches?.('[data-store-image]')) event.target.hidden = true;
    }, true);
    // An image may fail before the deferred script is ready.
    document.querySelectorAll('[data-store-image]').forEach(image => {
        if (image.complete && image.naturalWidth === 0) image.hidden = true;
    });
    const quantity = document.getElementById('productQuantity');
    if (!quantity) return;
    const buttons = [...document.querySelectorAll('[data-quantity-step]')];
    const update = () => {
        buttons.forEach(button => {
            const down = Number(button.dataset.quantityStep) < 0;
            button.disabled = down ? quantity.valueAsNumber <= Number(quantity.min) : quantity.valueAsNumber >= Number(quantity.max);
        });
    };
    buttons.forEach(button => button.addEventListener('click', () => {
        if (Number(button.dataset.quantityStep) < 0) quantity.stepDown();
        else quantity.stepUp();
        update();
    }));
    quantity.addEventListener('input', update);
    update();
})();
