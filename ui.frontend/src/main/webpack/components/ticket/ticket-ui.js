(function (window) {
    'use strict';

    function setVisible(element, visible) {
        if (!element) {
            return;
        }
        element.hidden = !visible;
    }

    function setMessage(element, message) {
        if (!element) {
            return;
        }
        element.textContent = message;
        element.hidden = !message;
    }

    function escapeHtml(value) {
        return String(value)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    }

    function slugify(value) {
        return String(value || '')
            .toLowerCase()
            .replace(/[^a-z0-9]+/g, '-')
            .replace(/^-+|-+$/g, '');
    }

    function statusBadgeModifier(status) {
        return 'status-' + slugify(status);
    }

    function priorityBadgeModifier(priority) {
        return 'priority-' + slugify(priority);
    }

    function createBadge(label, modifier) {
        var badge = document.createElement('span');
        badge.className = 'cmp-ticket-badge cmp-ticket-badge--' + modifier;
        badge.textContent = label;
        return badge;
    }

    function renderBadgeHtml(label, modifier) {
        return '<span class="cmp-ticket-badge cmp-ticket-badge--' + escapeHtml(modifier) + '">'
            + escapeHtml(label) + '</span>';
    }

    function formatApiError(error, fallback) {
        if (error && typeof error === 'object' && error.message) {
            return formatUserFacingError(error, fallback);
        }
        return fallback;
    }

    function formatUserFacingError(error, fallback) {
        if (!error || typeof error !== 'object') {
            return fallback;
        }

        var code = error.code || '';
        var message = error.message || fallback;

        if (code === 'INVALID_STATUS_TRANSITION') {
            return 'This status change is not allowed. ' + message;
        }
        if (code === 'VALIDATION_ERROR') {
            return message;
        }
        if (code === 'NOT_FOUND') {
            return message;
        }
        if (error.status === 500) {
            return 'A server error occurred. Please try again later.';
        }
        if (error.status === 0 || message === 'Failed to fetch') {
            return 'Unable to reach the server. Check your connection and try again.';
        }
        if (code && code !== 'API_ERROR') {
            return message + ' (' + code + ')';
        }
        return message;
    }

    function setFieldError(field, message) {
        if (!field) {
            return;
        }
        var fieldWrapper = field.closest('.cmp-ticket-app__field, .cmp-ticket-form__field, .cmp-ticket-detail__field');
        var errorElement = fieldWrapper ? fieldWrapper.querySelector('[data-cmp-hook-field-error]') : null;

        if (message) {
            field.setAttribute('aria-invalid', 'true');
            field.classList.add('cmp-ticket-app__input--invalid');
        } else {
            field.removeAttribute('aria-invalid');
            field.classList.remove('cmp-ticket-app__input--invalid');
        }

        if (errorElement) {
            errorElement.textContent = message;
            errorElement.hidden = !message;
        }
    }

    function clearFieldErrors(form) {
        if (!form) {
            return;
        }
        var fields = form.querySelectorAll('input, textarea, select');
        for (var i = 0; i < fields.length; i++) {
            setFieldError(fields[i], '');
        }
    }

    function withSubmitGuard(button, action) {
        if (!button || button.disabled) {
            return Promise.resolve();
        }
        button.disabled = true;
        button.setAttribute('aria-busy', 'true');
        return Promise.resolve().then(action).finally(function () {
            button.disabled = false;
            button.removeAttribute('aria-busy');
        });
    }

    window.MyticketsTicketUi = {
        setVisible: setVisible,
        setMessage: setMessage,
        escapeHtml: escapeHtml,
        slugify: slugify,
        statusBadgeModifier: statusBadgeModifier,
        priorityBadgeModifier: priorityBadgeModifier,
        createBadge: createBadge,
        renderBadgeHtml: renderBadgeHtml,
        formatApiError: formatApiError,
        formatUserFacingError: formatUserFacingError,
        setFieldError: setFieldError,
        clearFieldErrors: clearFieldErrors,
        withSubmitGuard: withSubmitGuard
    };
}(window));
