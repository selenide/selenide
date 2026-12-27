(function(webelement, text) {

  function triggerEvent(target, eventName) {
    if (document.createEventObject) {
      var event = document.createEventObject();
      target.fireEvent('on' + eventName, event);
    }
    else {
      var event = document.createEvent('HTMLEvents');
      event.initEvent(eventName, true, true);
      target.dispatchEvent(event);
    }
  }

  function trigger(target, eventNames) {
    for (var i in eventNames) {
      try {
        triggerEvent(target, eventNames[i]);
      }
      catch (staleElementException) {
        console.log('failed to trigger event', eventNames[i])
      }
    }
  }

  // React (and similar frameworks) intercept the `value` property of the element itself to track changes.
  // Calling the native setter of the prototype bypasses that interception, so that the following `input` event
  // is recognized as a real change.
  function setNativeValue(element, value) {
    var descriptor = Object.getOwnPropertyDescriptor(Object.getPrototypeOf(element), 'value');
    if (descriptor && descriptor.set) {
      descriptor.set.call(element, value);
    }
    else {
      element.value = value;
    }
  }

  if (webelement.getAttribute('readonly') !== null) return 'Cannot change value of readonly element';
  if (webelement.getAttribute('disabled') !== null) return 'Cannot change value of disabled element';

  if (document.activeElement !== webelement) {
    trigger(document.activeElement, ['blur']);
    webelement.focus();
  }
  var maxlength = webelement.getAttribute('maxlength') == null ? -1 : parseInt(webelement.getAttribute('maxlength'));
  var newValue = maxlength === -1 ? text : text.length <= maxlength ? text : text.substring(0, maxlength);
  setNativeValue(webelement, newValue);
  trigger(webelement, ['focus', 'keydown', 'keypress', 'input', 'keyup', 'change']);

  return "";
})(arguments[0], arguments[1]);

