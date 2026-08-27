(function () {
    'use strict';

    var api = window.MyticketsTicketApi;
    var ui = window.MyticketsTicketUi;

    var hooks = {
        form: '[data-cmp-hook-ticket-form="form"]',
        title: '[data-cmp-hook-ticket-form="title-heading"]',
        subtitle: '[data-cmp-hook-ticket-form="subtitle"]',
        error: '[data-cmp-hook-ticket-form="error"]',
        errorMessage: '[data-cmp-hook-ticket-form="error-message"]',
        success: '[data-cmp-hook-ticket-form="success"]',
        loading: '[data-cmp-hook-ticket-form="loading"]',
        fieldTitle: '[data-cmp-hook-ticket-form="title"]',
        fieldDescription: '[data-cmp-hook-ticket-form="description"]',
        fieldPriority: '[data-cmp-hook-ticket-form="priority"]',
        fieldAssignedTo: '[data-cmp-hook-ticket-form="assignedTo"]',
        submit: '[data-cmp-hook-ticket-form="submit"]'
    };

    function buildCreatePayload(element) {
        var assignedTo = element.querySelector(hooks.fieldAssignedTo);
        var payload = {
            title: element.querySelector(hooks.fieldTitle).value.trim(),
            description: element.querySelector(hooks.fieldDescription).value.trim(),
            priority: element.querySelector(hooks.fieldPriority).value
        };
        if (assignedTo && assignedTo.value.trim()) {
            payload.assignedTo = assignedTo.value.trim();
        }
        return payload;
    }

    function buildUpdatePayload(element) {
        var assignedTo = element.querySelector(hooks.fieldAssignedTo);
        return {
            title: element.querySelector(hooks.fieldTitle).value.trim(),
            description: element.querySelector(hooks.fieldDescription).value.trim(),
            priority: element.querySelector(hooks.fieldPriority).value,
            assignedTo: assignedTo && assignedTo.value.trim() ? assignedTo.value.trim() : null
        };
    }

    function populateForm(element, ticket) {
        element.querySelector(hooks.fieldTitle).value = ticket.title;
        element.querySelector(hooks.fieldDescription).value = ticket.description;
        element.querySelector(hooks.fieldPriority).value = ticket.priority;
        element.querySelector(hooks.fieldAssignedTo).value = ticket.assignedTo || '';
    }

    function redirectAfterCreate(element, ticket) {
        var redirectTarget = api.readDataAttribute(element, 'data-redirect-target');
        var listPage = api.readDataAttribute(element, 'data-list-page');
        var detailPage = api.readDataAttribute(element, 'data-detail-page');

        if (redirectTarget === 'list' && listPage) {
            window.location.href = listPage;
            return;
        }
        if (detailPage) {
            window.location.href = api.appendQueryParam(detailPage, 'ticketId', ticket.id);
            return;
        }
        if (listPage) {
            window.location.href = listPage;
        }
    }

    function setMode(element, editMode) {
        element.dataset.mode = editMode ? 'edit' : 'create';
        var heading = element.querySelector(hooks.title);
        var subtitle = element.querySelector(hooks.subtitle);
        var submit = element.querySelector(hooks.submit);

        if (heading) {
            heading.textContent = editMode ? 'Edit ticket' : 'Create ticket';
        }
        if (subtitle) {
            subtitle.textContent = editMode
                ? 'Update ticket details and save your changes.'
                : 'Submit a new support request. Required fields are marked with an asterisk.';
        }
        if (submit) {
            submit.textContent = editMode ? 'Save changes' : 'Create ticket';
        }
    }

    function validateForm(element) {
        var isValid = true;
        var titleField = element.querySelector(hooks.fieldTitle);
        var descriptionField = element.querySelector(hooks.fieldDescription);

        ui.clearFieldErrors(element.querySelector(hooks.form));

        if (!titleField.value.trim()) {
            ui.setFieldError(titleField, 'Title is required.');
            isValid = false;
        }
        if (!descriptionField.value.trim()) {
            ui.setFieldError(descriptionField, 'Description is required.');
            isValid = false;
        }

        return isValid;
    }

    function showFormError(element, message) {
        var error = element.querySelector(hooks.error);
        var errorMessage = element.querySelector(hooks.errorMessage);
        if (errorMessage) {
            errorMessage.textContent = message;
        }
        ui.setVisible(error, true);
        if (error) {
            error.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
        }
    }

    function initForm(element) {
        var ticketId = api.getQueryParam('ticketId');
        var editMode = Boolean(ticketId);
        var client = new api.TicketApiClient(api.readDataAttribute(element, 'data-api-base'));
        var form = element.querySelector(hooks.form);
        var submitButton = element.querySelector(hooks.submit);
        var loading = element.querySelector(hooks.loading);
        var listPage = api.readDataAttribute(element, 'data-list-page');
        var detailPage = api.readDataAttribute(element, 'data-detail-page');
        var canWrite = api.readDataAttribute(element, 'data-can-write') === 'true';
        var loginPath = api.readDataAttribute(element, 'data-login-path');

        setMode(element, editMode);
        ui.setVisible(element.querySelector(hooks.error), false);
        ui.setMessage(element.querySelector(hooks.success), '');

        if (!canWrite) {
            if (form) {
                form.querySelectorAll('input, textarea, select, button').forEach(function (field) {
                    field.disabled = true;
                });
            }
            if (submitButton) {
                submitButton.hidden = true;
            }
        }

        if (editMode) {
            ui.setVisible(loading, true);
            client.getTicket(ticketId).then(function (ticket) {
                populateForm(element, ticket);
            }).catch(function (e) {
                if (api.handleAuthApiError(e, loginPath)) {
                    return;
                }
                showFormError(element, ui.formatApiError(e, 'Failed to load ticket.'));
            }).finally(function () {
                ui.setVisible(loading, false);
            });
        }

        if (!form || !canWrite) {
            return;
        }

        form.addEventListener('submit', function (event) {
            event.preventDefault();
            ui.setVisible(element.querySelector(hooks.error), false);
            ui.setMessage(element.querySelector(hooks.success), '');

            if (!validateForm(element)) {
                showFormError(element, 'Please correct the highlighted fields.');
                return;
            }

            ui.withSubmitGuard(submitButton, function () {
                if (editMode) {
                    return client.updateTicket(ticketId, buildUpdatePayload(element)).then(function (updated) {
                        ui.setMessage(element.querySelector(hooks.success), 'Ticket updated successfully.');
                        populateForm(element, updated);
                        if (detailPage) {
                            window.setTimeout(function () {
                                window.location.href = api.appendQueryParam(detailPage, 'ticketId', updated.id);
                            }, 600);
                        }
                    }).catch(function (e) {
                        if (api.handleAuthApiError(e, loginPath)) {
                            return;
                        }
                        showFormError(element, ui.formatApiError(e, 'Request failed.'));
                    });
                }

                return client.createTicket(buildCreatePayload(element)).then(function (created) {
                    ui.setMessage(element.querySelector(hooks.success), 'Ticket created successfully. Redirecting…');
                    window.setTimeout(function () {
                        redirectAfterCreate(element, created);
                    }, 600);
                }).catch(function (e) {
                    if (api.handleAuthApiError(e, loginPath)) {
                        return;
                    }
                    showFormError(element, ui.formatApiError(e, 'Request failed.'));
                });
            });
        });

        if (editMode && listPage) {
            var cancel = element.querySelector('[data-cmp-hook-ticket-form="cancel"]');
            if (cancel) {
                cancel.setAttribute('href', api.appendQueryParam(detailPage || listPage, 'ticketId', ticketId));
            }
        }
    }

    api.initComponent('[data-cmp-is="ticket-form"]', initForm);
}());
