(function (window) {
    'use strict';

    var DEFAULT_TICKETS_API_PATH = '/bin/mytickets/api/tickets';
    var CSRF_TOKEN_URL = '/libs/granite/csrf/token.json';
    var cachedCsrfToken = null;

    function isMutationMethod(method) {
        return method !== 'GET' && method !== 'HEAD' && method !== 'OPTIONS';
    }

    function fetchCsrfToken() {
        return fetch(CSRF_TOKEN_URL, {
            method: 'GET',
            credentials: 'same-origin',
            headers: {
                Accept: 'application/json'
            }
        }).then(function (response) {
            if (!response.ok) {
                throw new TicketApiError(response.status, 'CSRF_TOKEN_ERROR', 'Failed to obtain CSRF token.');
            }
            return response.json();
        }).then(function (payload) {
            cachedCsrfToken = payload.token || '';
            return cachedCsrfToken;
        });
    }

    function getCsrfToken(forceRefresh) {
        if (!forceRefresh && cachedCsrfToken) {
            return Promise.resolve(cachedCsrfToken);
        }
        return fetchCsrfToken();
    }

    function clearCsrfToken() {
        cachedCsrfToken = null;
    }

    function TicketApiError(status, code, message) {
        this.status = status;
        this.code = code;
        this.message = message;
        Error.call(this, message);
    }
    TicketApiError.prototype = Object.create(Error.prototype);
    TicketApiError.prototype.constructor = TicketApiError;

    function normalizeBasePath(basePath) {
        var trimmed = (basePath || DEFAULT_TICKETS_API_PATH).trim();
        return trimmed.endsWith('/') && trimmed.length > 1 ? trimmed.slice(0, -1) : trimmed;
    }

    function TicketApiClient(basePath) {
        this.basePath = normalizeBasePath(basePath);
    }

    TicketApiClient.prototype.listTickets = function (params) {
        params = params || {};
        var searchParams = new URLSearchParams();
        if (params.q) {
            searchParams.set('q', params.q);
        }
        if (params.status) {
            searchParams.set('status', params.status);
        }
        var query = searchParams.toString();
        var path = query ? this.basePath + '?' + query : this.basePath;
        return this.request('GET', path);
    };

    TicketApiClient.prototype.getTicket = function (ticketId) {
        return this.request('GET', this.basePath + '/' + encodeURIComponent(ticketId));
    };

    TicketApiClient.prototype.createTicket = function (body) {
        return this.request('POST', this.basePath, body, [201]);
    };

    TicketApiClient.prototype.updateTicket = function (ticketId, body) {
        return this.request('PATCH', this.basePath + '/' + encodeURIComponent(ticketId), body);
    };

    TicketApiClient.prototype.changeStatus = function (ticketId, status) {
        return this.request(
            'POST',
            this.basePath + '/' + encodeURIComponent(ticketId) + '/status',
            { status: status }
        );
    };

    TicketApiClient.prototype.listComments = function (ticketId) {
        return this.request('GET', this.basePath + '/' + encodeURIComponent(ticketId) + '/comments');
    };

    TicketApiClient.prototype.createComment = function (ticketId, body) {
        return this.request(
            'POST',
            this.basePath + '/' + encodeURIComponent(ticketId) + '/comments',
            body,
            [201]
        );
    };

    function performRequest(method, path, body, successStatuses, hasRetried) {
        successStatuses = successStatuses || [200];
        hasRetried = hasRetried || false;

        function sendRequest(csrfToken) {
            var headers = {
                Accept: 'application/json',
                'Content-Type': 'application/json'
            };
            if (csrfToken) {
                headers['CSRF-Token'] = csrfToken;
            }

            var init = {
                method: method,
                credentials: 'same-origin',
                headers: headers
            };
            if (body !== undefined) {
                init.body = JSON.stringify(body);
            }

            return fetch(path, init).then(function (response) {
                if (successStatuses.indexOf(response.status) !== -1) {
                    return response.json();
                }

                if (response.status === 403 && isMutationMethod(method) && !hasRetried) {
                    clearCsrfToken();
                    return getCsrfToken(true).then(function () {
                        return performRequest(method, path, body, successStatuses, true);
                    });
                }

                return response.json().catch(function () {
                    return {};
                }).then(function (payload) {
                    var code = (payload.error && payload.error.code) || 'API_ERROR';
                    var message = (payload.error && payload.error.message)
                        || ('Request failed with status ' + response.status);
                    throw new TicketApiError(response.status, code, message);
                });
            });
        }

        if (isMutationMethod(method)) {
            return getCsrfToken(false).then(sendRequest);
        }

        return sendRequest(null);
    }

    TicketApiClient.prototype.request = function (method, path, body, successStatuses, hasRetried) {
        return performRequest(method, path, body, successStatuses, hasRetried);
    };

    function readDataAttribute(element, name) {
        return element.getAttribute(name) || '';
    }

    function getQueryParam(name) {
        return new URLSearchParams(window.location.search).get(name) || '';
    }

    function appendQueryParam(url, name, value) {
        if (!url) {
            return '';
        }
        var separator = url.indexOf('?') !== -1 ? '&' : '?';
        return url + separator + encodeURIComponent(name) + '=' + encodeURIComponent(value);
    }

    function formatDate(value) {
        if (!value) {
            return '';
        }
        var date = new Date(value);
        return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
    }

    function debounce(fn, delayMs) {
        var timeoutId;
        return function debounced() {
            var args = arguments;
            window.clearTimeout(timeoutId);
            timeoutId = window.setTimeout(function () {
                fn.apply(null, args);
            }, delayMs);
        };
    }

    function initComponent(selector, initializer) {
        function bootstrap() {
            var elements = document.querySelectorAll(selector);
            for (var i = 0; i < elements.length; i++) {
                var element = elements[i];
                if (element.dataset.cmpInitialized === 'true') {
                    continue;
                }
                element.dataset.cmpInitialized = 'true';
                element.removeAttribute('data-cmp-is');
                initializer(element);
            }
        }

        if (document.readyState !== 'loading') {
            bootstrap();
        } else {
            document.addEventListener('DOMContentLoaded', bootstrap);
        }

        var Observer = window.MutationObserver
            || window.WebKitMutationObserver
            || window.MozMutationObserver;
        if (!Observer) {
            return;
        }

        var body = document.querySelector('body');
        if (!body) {
            return;
        }

        new Observer(function (mutations) {
            mutations.forEach(function (mutation) {
                var nodes = [].slice.call(mutation.addedNodes);
                nodes.forEach(function (node) {
                    if (!(node instanceof HTMLElement)) {
                        return;
                    }
                    if (node.matches(selector) || (node.querySelector && node.querySelector(selector))) {
                        bootstrap();
                    }
                });
            });
        }).observe(body, {
            subtree: true,
            childList: true
        });
    }

    window.MyticketsTicketApi = {
        DEFAULT_TICKETS_API_PATH: DEFAULT_TICKETS_API_PATH,
        TicketApiError: TicketApiError,
        TicketApiClient: TicketApiClient,
        readDataAttribute: readDataAttribute,
        getQueryParam: getQueryParam,
        appendQueryParam: appendQueryParam,
        formatDate: formatDate,
        debounce: debounce,
        initComponent: initComponent
    };
}(window));
