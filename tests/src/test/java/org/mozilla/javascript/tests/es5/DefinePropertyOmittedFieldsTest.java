/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.javascript.tests.es5;

import org.junit.jupiter.api.Test;
import org.mozilla.javascript.testutils.Utils;

/**
 * A property descriptor may leave out any field. [[DefineOwnProperty]] then keeps that attribute of
 * an existing property, or takes its default when the property changes between data and accessor.
 *
 * <p>See <a href="https://github.com/mozilla/rhino/issues/777">issue 777</a>.
 */
public class DefinePropertyOmittedFieldsTest {

    private static final String HELPERS =
            "function t(f) { try { f(); return 'no error'; } catch (e) { return e.name; } }\n"
                    + "function d(o, k) {"
                    + " return JSON.stringify(Object.getOwnPropertyDescriptor(o, k)); }\n";

    @Test
    public void topLevelVar() {
        Utils.assertWithAllModes_ES6(
                "{\"value\":6,\"writable\":false,\"enumerable\":true,\"configurable\":false}",
                HELPERS
                        + "var a = 6;\n"
                        + "Object.defineProperty(this, 'a', { writable: false });\n"
                        + "d(this, 'a')");
    }

    @Test
    public void nonConfigurableEnumerableProperty() {
        Utils.assertWithAllModes_ES6(
                "no error no error no error true"
                        + " {\"value\":2,\"writable\":false,\"enumerable\":true,\"configurable\":false}",
                HELPERS
                        + "var o = Object.seal({ p: 1 });\n"
                        + "[t(function () { Object.defineProperty(o, 'p', {}); }),\n"
                        + " t(function () { Object.defineProperty(o, 'p', { value: 2 }); }),\n"
                        + " t(function () {"
                        + " Object.defineProperties(o, { p: { configurable: false } }); }),\n"
                        + " Reflect.defineProperty(o, 'p', { writable: false }),\n"
                        + " d(o, 'p')].join(' ')");
    }

    @Test
    public void nonConfigurableAccessorPropertyStaysAccessor() {
        Utils.assertWithAllModes_ES6(
                "TypeError TypeError false 1 1",
                HELPERS
                        + "function g() { return 1; }\n"
                        + "var o = Object.defineProperty({}, 'p', { get: g });\n"
                        + "var e = Object.defineProperty({}, 'p', { get: g, enumerable: true });\n"
                        + "[t(function () { Object.defineProperty(o, 'p', { value: undefined }); }),\n"
                        + " t(function () { Object.defineProperty(e, 'p', { writable: false }); }),\n"
                        + " Reflect.defineProperty(o, 'p', { writable: false }),\n"
                        + " o.p, e.p].join(' ')");
    }

    @Test
    public void accessorPropertyTurnedIntoDataPropertyIsNotWritable() {
        Utils.assertWithAllModes_ES6(
                "{\"value\":2,\"writable\":false,\"enumerable\":true,\"configurable\":true}",
                HELPERS
                        + "var o = { p: 1 };\n"
                        + "Object.defineProperty(o, 'p', { get: function () { return 1; } });\n"
                        + "Object.defineProperty(o, 'p', { value: 2 });\n"
                        + "d(o, 'p')");
    }

    @Test
    public void argumentsElementKeepsOmittedAttributes() {
        Utils.assertWithAllModes_ES6(
                "{\"value\":2,\"writable\":true,\"enumerable\":false,\"configurable\":true} 2 3",
                HELPERS
                        + "function f(a) {\n"
                        + "  Object.defineProperty(arguments, '0', { enumerable: false });\n"
                        + "  Object.defineProperty(arguments, '0', { value: 2 });\n"
                        + "  var r = [d(arguments, '0'), a];\n"
                        + "  a = 3;\n"
                        + "  r.push(arguments[0]);\n"
                        + "  return r.join(' ');\n"
                        + "}\n"
                        + "f(1)");
    }

    @Test
    public void argumentsElementMadeReadOnlyKeepsItsValue() {
        Utils.assertWithAllModes_ES6(
                "{\"value\":2,\"writable\":false,\"enumerable\":false,\"configurable\":true} 2",
                HELPERS
                        + "function f(a) {\n"
                        + "  Object.defineProperty(arguments, '0', { enumerable: false });\n"
                        + "  a = 2;\n"
                        + "  Object.defineProperty(arguments, '0', { writable: false });\n"
                        + "  a = 3;\n"
                        + "  return d(arguments, '0') + ' ' + arguments[0];\n"
                        + "}\n"
                        + "f(1)");
    }

    @Test
    public void elementOfNonExtensibleArguments() {
        Utils.assertWithAllModes_ES6(
                "{\"value\":1,\"writable\":true,\"enumerable\":false,\"configurable\":true}",
                HELPERS
                        + "function f(a) {\n"
                        + "  Object.preventExtensions(arguments);\n"
                        + "  Object.defineProperty(arguments, '0', { enumerable: false });\n"
                        + "  return d(arguments, '0');\n"
                        + "}\n"
                        + "f(1)");
    }

    @Test
    public void failedDeleteOfArgumentsElement() {
        Utils.assertWithAllModes_ES6(
                "false 3",
                "function f(a) {\n"
                        + "  Object.defineProperty(arguments, '0', { configurable: false });\n"
                        + "  var deleted = delete arguments[0];\n"
                        + "  a = 3;\n"
                        + "  return deleted + ' ' + arguments[0];\n"
                        + "}\n"
                        + "f(1)");
    }

    @Test
    public void nonIndexKeyOfArguments() {
        Utils.assertWithAllModes_ES6(
                "{\"value\":2,\"writable\":false,\"enumerable\":false,\"configurable\":false} 1 1",
                HELPERS
                        + "function f(a) {\n"
                        + "  Object.defineProperty(arguments, '0.0', { value: 2 });\n"
                        + "  return [d(arguments, '0.0'), a, arguments[0]].join(' ');\n"
                        + "}\n"
                        + "f(1)");
    }
}
