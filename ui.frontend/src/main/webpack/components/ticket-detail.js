(function () {
    'use strict';

    var api = window.MyticketsTicketApi;
    var ui = window.MyticketsTicketUi;
    var hints = window.MyticketsTicketStatusHints;

    var hooks = {
        loading: '[data-cmp-hook-ticket-detail="loading"]',
        error: '[data-cmp-hook-ticket-detail="error"]',
        errorMessage: '[data-cmp-hook-ticket-detail="error-message"]',
        notFound: '[data-cmp-hook-ticket-detail="not-found"]',
        content: '[data-cmp-hook-ticket-detail="content"]',
        ticketId: '[data-cmp-hook-ticket-detail="ticket-id"]',
        title: '[data-cmp-hook-ticket-detail="title"]',
        status: '[data-cmp-hook-ticket-detail="status"]',
        statusBadge: '[data-cmp-hook-ticket-detail="status-badge"]',
        fieldsForm: '[data-cmp-hook-ticket-detail="fields-form"]',
        fieldTitle: '[data-cmp-hook-ticket-detail="field-title"]',
        fieldDescription: '[data-cmp-hook-ticket-detail="field-description"]',
        fieldPriority: '[data-cmp-hook-ticket-detail="field-priority"]',
        fieldAssignedTo: '[data-cmp-hook-ticket-detail="field-assignedTo"]',
        createdBy: '[data-cmp-hook-ticket-detail="created-by"]',
        createdAt: '[data-cmp-hook-ticket-detail="created-at"]',
        updatedAt: '[data-cmp-hook-ticket-detail="updated-at"]',
        fieldsError: '[data-cmp-hook-ticket-detail="fields-error"]',
        fieldsSuccess: '[data-cmp-hook-ticket-detail="fields-success"]',
        saveFields: '[data-cmp-hook-ticket-detail="save-fields"]',
        statusButtons: '[data-cmp-hook-ticket-detail="status-button"]',
        statusError: '[data-cmp-hook-ticket-detail="status-error"]',
        statusSuccess: '[data-cmp-hook-ticket-detail="status-success"]',
        commentsList: '[data-cmp-hook-ticket-detail="comments-list"]',
        commentForm: '[data-cmp-hook-ticket-detail="comment-form"]',
        commentMessage: '[data-cmp-hook-ticket-detail="comment-message"]',
        commentError: '[data-cmp-hook-ticket-detail="comment-error"]',
        commentSubmit: '[data-cmp-hook-ticket-detail="comment-submit"]'
    };

    function renderStatusBadge(container, status) {
        if (!container) {
            return;
        }
        container.innerHTML = '';
        container.appendChild(ui.createBadge(status, ui.statusBadgeModifier(status)));
    }

    function renderComments(list, comments) {
        if (!list) {
            return;
        }
        list.innerHTML = '';

        if (!comments.length) {
            var empty = document.createElement('li');
            empty.className = 'cmp-ticket-detail__comments-empty';
            empty.textContent = 'No comments yet. Be the first to add an update.';
            list.appendChild(empty);
            return;
        }

        comments.forEach(function (comment) {
            var item = document.createElement('li');
            item.className = 'cmp-ticket-detail__comment';

            var header = document.createElement('div');
            header.className = 'cmp-ticket-detail__comment-header';

            var author = document.createElement('span');
            author.className = 'cmp-ticket-detail__comment-author';
            author.textContent = comment.createdBy;

            var time = document.createElement('time');
            time.className = 'cmp-ticket-detail__comment-time';
            time.dateTime = comment.createdAt || '';
            time.textContent = api.formatDate(comment.createdAt);

            var message = document.createElement('p');
            message.className = 'cmp-ticket-detail__comment-message';
            message.textContent = comment.message;

            header.appendChild(author);
            header.appendChild(time);
            item.appendChild(header);
            item.appendChild(message);
            list.appendChild(item);
        });
    }

    function updateStatusButtons(element, currentStatus) {
        var suggested = hints.getSuggestedStatusTargets(currentStatus);
        var buttons = element.querySelectorAll(hooks.statusButtons);

        for (var i = 0; i < buttons.length; i++) {
            var button = buttons[i];
            var targetStatus = button.getAttribute('data-status') || '';
            var isCurrent = targetStatus === currentStatus;
            var isSuggested = suggested.indexOf(targetStatus) !== -1;

            button.disabled = isCurrent || !isSuggested;
            button.setAttribute('aria-pressed', isCurrent ? 'true' : 'false');
            button.setAttribute('aria-label', isCurrent
                ? targetStatus + ' (current status)'
                : 'Change status to ' + targetStatus);
        }
    }

    function populateTicket(element, ticket) {
        var ticketIdEl = element.querySelector(hooks.ticketId);
        if (ticketIdEl) {
            ticketIdEl.textContent = ticket.id;
        }

        element.querySelector(hooks.title).textContent = ticket.title;

        var statusContainer = element.querySelector(hooks.status);
        if (statusContainer) {
            statusContainer.innerHTML = '';
            statusContainer.appendChild(ui.createBadge(ticket.status, ui.statusBadgeModifier(ticket.status)));
        }
        renderStatusBadge(element.querySelector(hooks.statusBadge), ticket.status);

        element.querySelector(hooks.fieldTitle).value = ticket.title;
        element.querySelector(hooks.fieldDescription).value = ticket.description;
        element.querySelector(hooks.fieldPriority).value = ticket.priority;
        element.querySelector(hooks.fieldAssignedTo).value = ticket.assignedTo || '';
        element.querySelector(hooks.createdBy).textContent = ticket.createdBy;
        element.querySelector(hooks.createdAt).textContent = api.formatDate(ticket.createdAt);
        element.querySelector(hooks.updatedAt).textContent = api.formatDate(ticket.updatedAt);
        updateStatusButtons(element, ticket.status);
    }

    function setAlertMessage(element, selector, message, visible) {
        var alert = element.querySelector(selector);
        if (!alert) {
            return;
        }
        if (visible) {
            alert.textContent = message;
            alert.hidden = false;
        } else {
            alert.textContent = '';
            alert.hidden = true;
        }
    }

    function initDetail(element) {
        var ticketId = api.getQueryParam('ticketId');
        var client = new api.TicketApiClient(api.readDataAttribute(element, 'data-api-base'));
        var canWrite = api.readDataAttribute(element, 'data-can-write') === 'true';
        var loginPath = api.readDataAttribute(element, 'data-login-path');
        var currentStatus = '';
        var loading = element.querySelector(hooks.loading);
        var error = element.querySelector(hooks.error);
        var errorMessage = element.querySelector(hooks.errorMessage);
        var notFound = element.querySelector(hooks.notFound);
        var content = element.querySelector(hooks.content);
        var fieldsForm = element.querySelector(hooks.fieldsForm);
        var commentForm = element.querySelector(hooks.commentForm);
        var commentsList = element.querySelector(hooks.commentsList);
        var saveFieldsButton = element.querySelector(hooks.saveFields);
        var commentSubmitButton = element.querySelector(hooks.commentSubmit);

        ui.setVisible(content, false);

        function loadTicket() {
            ui.setVisible(loading, true);
            ui.setVisible(error, false);
            ui.setVisible(notFound, false);
            setAlertMessage(element, hooks.fieldsError, '', false);
            setAlertMessage(element, hooks.fieldsSuccess, '', false);
            setAlertMessage(element, hooks.statusError, '', false);
            setAlertMessage(element, hooks.statusSuccess, '', false);

            if (!ticketId) {
                ui.setVisible(notFound, true);
                ui.setVisible(loading, false);
                return Promise.resolve(null);
            }

            return client.getTicket(ticketId).then(function (ticket) {
                populateTicket(element, ticket);
                currentStatus = ticket.status;
                return client.listComments(ticketId).then(function (comments) {
                    renderComments(commentsList, comments.items);
                    ui.setVisible(content, true);
                    return ticket;
                });
            }).catch(function (e) {
                if (api.handleAuthApiError(e, loginPath)) {
                    return null;
                }
                if (e instanceof api.TicketApiError && e.status === 404) {
                    ui.setVisible(notFound, true);
                } else {
                    if (errorMessage) {
                        errorMessage.textContent = ui.formatApiError(e, 'Failed to load ticket.');
                    }
                    ui.setVisible(error, true);
                }
                return null;
            }).finally(function () {
                ui.setVisible(loading, false);
            });
        }

        if (fieldsForm && !canWrite) {
            fieldsForm.querySelectorAll('input, textarea, select, button').forEach(function (field) {
                field.disabled = true;
            });
            element.querySelectorAll(hooks.statusButtons).forEach(function (button) {
                button.disabled = true;
            });
            if (commentForm) {
                commentForm.querySelectorAll('input, textarea, button').forEach(function (field) {
                    field.disabled = true;
                });
            }
        }

        if (fieldsForm && canWrite) {
            fieldsForm.addEventListener('submit', function (event) {
                event.preventDefault();
                if (!ticketId) {
                    return;
                }
                setAlertMessage(element, hooks.fieldsError, '', false);
                setAlertMessage(element, hooks.fieldsSuccess, '', false);

                ui.withSubmitGuard(saveFieldsButton, function () {
                    var assignedTo = element.querySelector(hooks.fieldAssignedTo);
                    var payload = {
                        title: element.querySelector(hooks.fieldTitle).value.trim(),
                        description: element.querySelector(hooks.fieldDescription).value.trim(),
                        priority: element.querySelector(hooks.fieldPriority).value,
                        assignedTo: assignedTo && assignedTo.value.trim() ? assignedTo.value.trim() : null
                    };

                    return client.updateTicket(ticketId, payload).then(function (updated) {
                        populateTicket(element, updated);
                        currentStatus = updated.status;
                        setAlertMessage(element, hooks.fieldsSuccess, 'Changes saved successfully.', true);
                    }).catch(function (e) {
                        if (api.handleAuthApiError(e, loginPath)) {
                            return;
                        }
                        setAlertMessage(
                            element,
                            hooks.fieldsError,
                            ui.formatApiError(e, 'Failed to update ticket.'),
                            true
                        );
                    });
                });
            });
        }

        var statusButtons = element.querySelectorAll(hooks.statusButtons);
        for (var i = 0; i < statusButtons.length; i++) {
            (function (button) {
                button.addEventListener('click', function () {
                    if (!ticketId || button.disabled) {
                        return;
                    }
                    var status = button.getAttribute('data-status');
                    if (!status) {
                        return;
                    }
                    setAlertMessage(element, hooks.statusError, '', false);
                    setAlertMessage(element, hooks.statusSuccess, '', false);
                    button.disabled = true;

                    client.changeStatus(ticketId, status).then(function (updated) {
                        populateTicket(element, updated);
                        currentStatus = updated.status;
                        setAlertMessage(
                            element,
                            hooks.statusSuccess,
                            'Status updated to ' + updated.status + '.',
                            true
                        );
                    }).catch(function (e) {
                        if (api.handleAuthApiError(e, loginPath)) {
                            return;
                        }
                        setAlertMessage(
                            element,
                            hooks.statusError,
                            ui.formatApiError(e, 'Failed to change status.'),
                            true
                        );
                        return loadTicket();
                    }).finally(function () {
                        updateStatusButtons(element, currentStatus);
                    });
                });
            }(statusButtons[i]));
        }

        if (commentForm) {
            commentForm.addEventListener('submit', function (event) {
                event.preventDefault();
                if (!ticketId) {
                    return;
                }
                setAlertMessage(element, hooks.commentError, '', false);

                var messageField = element.querySelector(hooks.commentMessage);
                if (!messageField.value.trim()) {
                    setAlertMessage(element, hooks.commentError, 'Comment message is required.', true);
                    return;
                }

                ui.withSubmitGuard(commentSubmitButton, function () {
                    return client.createComment(ticketId, {
                        message: messageField.value.trim()
                    }).then(function () {
                        messageField.value = '';
                        return client.listComments(ticketId);
                    }).then(function (comments) {
                        renderComments(commentsList, comments.items);
                    }).catch(function (e) {
                        if (api.handleAuthApiError(e, loginPath)) {
                            return;
                        }
                        setAlertMessage(
                            element,
                            hooks.commentError,
                            ui.formatApiError(e, 'Failed to add comment.'),
                            true
                        );
                    });
                });
            });
        }

        loadTicket();
    }

    api.initComponent('[data-cmp-is="ticket-detail"]', initDetail);
}());
