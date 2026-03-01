
## element.addEventListener('event', function, optional_parameters);
a function or method in programming that waits for a specific action or event to occur

## Fetch api 
fetch('/api/data')
  .then(response => {
    // Check for network/HTTP errors (e.g., 404 Not Found, 500 Server Error)
    if (!response.ok) {
      // If the response is not "ok" (status 200-299), 
      // throw an error to trigger the .catch() block.
      throw new Error('HTTP error! status: ' + response.status);
    }
    // Parse the response body as JSON
    return response.json();
  })
  .then(data => {
    // Check for application-level errors within the data payload
    if (data.error) {
      alert(data.error);
      return; // Stop execution of subsequent .then()
    }
    // Process the successful data
    console.log('Data received:', data);
  })
  .catch(error => {
    // Handle any errors thrown in the process (network errors, JSON parsing errors, etc.)
    console.error('An error occurred:', error);
    alert('An unexpected error occurred. Please try again.');
  });



fetch({ }): This initiates an HTTP request. However, it is missing the mandatory URL parameter for the endpoint you want to fetch data from. When fetch() successfully connects, it returns a Promise that resolves to a Response object.

.then(res => res.json()): The first .then() handles the initial Response object (res).

res: This is a parameter representing the Response object returned by the fetch() request once it has successfully received the initial response (e.g., headers have been read).
=>: This is the syntax for an arrow function, which is a concise way to write a function in modern JavaScript.

res.json() is a method that reads the response body stream to completion and parses the data as JSON.
This method returns a new Promise, which, when resolved, provides the actual JavaScript object or array resulting from the JSON parsing.

.then(data => {}): The second .then() handles the resolved value of the res.json() promise.

The data parameter within this function is the parsed JavaScript object ready for use within your application (e.g., displaying it in the UI, logging it to the console, or passing it to other functions).

## Normalise database column
const normalize = c => c.includes(".") ? c : `${baseTable}.${c}`;

const normalize = c => ...: Declares an immutable function named normalize that takes a single argument c (typically a column name, e.g., 'id', 'name').
c.includes(".") ? c : ...: Checks if the column name already contains a dot (which implies it is already aliased, like 'users.id'). If it does, it returns the string as is.
${baseTable}.${c}: If the column name does not contain a dot, it prepends a baseTable variable (e.g., 'users') to the column name, turning 'id' into 'users.id

## resp.getWriter().write(sb.toString());
used to send text data from the server back to the client (typically a web browser) as part of the HTTP response

## let
let x = 1;

if (x === 1) {
  let x = 2;

  console.log(x);
  // Expected output: 2
}

console.log(x);
// Expected output: 1


## const

const number = 42;

try {
  number = 99;
} catch (err) {
  console.log(err);
  // Expected output: TypeError: invalid assignment to const 'number'
  // (Note: the exact output may be browser-dependent)
}

console.log(number);
// Expected output: 42

## Functions

Functions are one of the fundamental building blocks in JavaScript. A function in JavaScript is similar to a procedure—a set of statements that performs a task or calculates a value, but for a procedure to qualify as a function, it should take some input and return an output where there is some obvious relationship between the input and the output. To use a function, you must define it somewhere in the scope from which you wish to call it.

## Object Literals

In JavaScript, an object literal is the simplest and most common way to create an object. It uses a pair of curly braces {} to define a set of key-value pairs, where each key (or property name) is followed by a colon and its corresponding value.

Syntax

let student = {
  name: "Rahul",
  age: 20,
  course: "Computer Science"
};

## computed object keys

In JavaScript,
computed object keys (or computed property names) allow you to use an expression, such as a variable or a more complex calculation, in square brackets [] to dynamically determine the property name of an object at runtime. 

const dynamicKey = 'fruit';
const value = 'apple';

const myObject = {
  name: 'John',
  age: 30,
  [dynamicKey]: value, // The property name is computed from the value of dynamicKey
  ['total' + 'Count']: 42 // Expressions are also allowed
};

console.log(myObject);
// Output: { name: 'John', age: 30, fruit: 'apple', totalCount: 42 }

## Promise
The Promise object represents the eventual completion (or failure) of an asynchronous operation and its resulting value.

## Promise.all()

Promise.all runs promises in parallel and resolves only when all succeed; it rejects if even one fails.

const p1 = new Promise(res => setTimeout(() => res("A"), 3000));
const p2 = new Promise(res => setTimeout(() => res("B"), 1000));
const p3 = new Promise(res => setTimeout(() => res("C"), 2000));

Promise.all([p1, p2, p3])
  .then(result => console.log(result));

timeline
1s → p2 done
2s → p3 done
3s → p1 done

output
["A", "B", "C"]


## Promise.any
Don’t care who finishes first — just gives the first success.

Resolves as soon as the first promise fulfills
Ignores rejections until all fail

Promise.any([
  Promise.reject("Error 1"),
  Promise.resolve("Success"),
  Promise.resolve("Another success")
])
.then(console.log)
.catch(console.error);

output
Success

## Promise.race

first result wins (success OR failure)


Promise.race([
  new Promise(res => setTimeout(() => res("Fast"), 1000)),
  new Promise(res => setTimeout(() => res("Slow"), 3000))
])
.then(console.log);       

output
Fast

## document elementing selecting
* document.getElementById
  selecting element by id
* document.querySelector
  selecting the first occuring css selector
* document.querySelectorAll
  selecting the All occuring css selector
* element.closest
  traverse up the DOM tree from a starting element to find the nearest ancestor element that matches a specified CSS selector

## DOM Creation & Manipulation
* document.createElement
  reates a new HTML element of the type
* appendChild
  add a new node to the end of the list of children of a specified parent node
* cloneNode(true)
  add a new node to the end of the list of children of a specified parent node
* remove
  you can remove an HTML element from the DOM
* innerHTML
  Used to get or set the HTML markup and content contained within a specified element in the Document Object Model.
* textContent
  a powerful tool in JavaScript's Document Object Model (DOM) for managing the text within an element
* value
  In JavaScript, you do not use document.value directly. The value property is used with specific HTML elements (like <input>, <select>, and <textarea>) that have a value, after selecting that element from the Document Object Model (DOM). 

## contenteditable
  an HTML global attribute that makes any HTML element (such as <div>, <p>, or <span>) directly editable by the user, appearing with a browser-native caret
 
## dataset

The term "dataset" in JavaScript generally refers to one of two concepts: the
HTMLElement.dataset property for accessing custom HTML data-* attributes, or a general structured collection of data (commonly represented as an array of objects) used for analysis or display. 

## css class management

* classList.add
  This method adds one or more classes to an element. If a class already exists, it is simply ignored, and no error is throw
* classList.remove
  This method removes one or more specified classes from an element. Attempting to remove a class that does not exist does not throw an error and simply does nothing
* classList.contains
  This method checks if a specified class exists on an element. It is a read-only check and returns a boolean value (true or false). 

## event handling

Here are **quick, simple, exam-/revision-friendly notes** 👇
(No fluff, just what you need.)

---

## `addEventListener`

* Attaches an event handler to an element

```js
element.addEventListener("click", handler);
```

* Can attach **multiple listeners**
* Better than inline `onclick`

---

## `click` event

* Fires when a user **clicks** an element

```js
button.addEventListener("click", () => {});
```

* Works on buttons, links, divs, etc.

---

## `change` event

* Fires when a value **changes AND loses focus**
* Mostly for `<input>`, `<select>`

```js
select.addEventListener("change", () => {});
```

---

## `input` event

* Fires **immediately** when value changes
* Every keystroke

```js
input.addEventListener("input", () => {});
```

* Better than `change` for live validation

---

## `blur` event

* Fires when element **loses focus**

```js
input.addEventListener("blur", () => {});
```

* Used for validation after user leaves field

---

## `DOMContentLoaded`

* Fires when **HTML is fully loaded**
* Before images, CSS, etc.

```js
document.addEventListener("DOMContentLoaded", () => {});
```

* Safe place to access DOM elements

---

## Event Capturing Phase

* Event travels **top → bottom**

```
document → body → element
```

* Default is **false**

```js
addEventListener("click", handler, true);
```

---

## Event Delegation

* Attach **one listener to parent**
* Handle events from children
* Uses **event bubbling**

```js
parent.addEventListener("click", e => {
  if (e.target.matches("button")) {
    // handle
  }
});
```

✔ Efficient
✔ Works for dynamic elements

---

## `e.target`

* Element that **actually triggered** the event

```js
console.log(e.target);
```

* May be child, not the listener element

---

## `e.target.matches(selector)`

* Checks if target matches a CSS selector

```js
e.target.matches(".btn")
```

* Common in event delegation

---

## `e.target.closest(selector)`

* Finds **nearest parent (or itself)** matching selector

```js
e.target.closest(".row")
```

* Useful when clicking inside nested elements

---

## `fetch`

* Used to make **HTTP requests**
* Returns a **Promise**

```js
fetch(url)
```

---

## `GET` request

* Used to **fetch data**
* Default method of `fetch`

```js
fetch("/api/users")
```

* No request body

---

## `POST` request

* Used to **send data** to server

```js
fetch("/api/users", {
  method: "POST",
  body: data
});
```

---

## `headers`

* Provide **metadata** about request/response

```js
headers: {
  "Content-Type": "application/json"
}
```

* Tell server how to read data

---

## `Content-Type`

* Tells server **format of data**

```text
application/json
```

* Common values:

  * `application/json`
  * `text/plain`
  * `multipart/form-data`

---

## `JSON.stringify`

* Converts **JS object → JSON string**

```js
JSON.stringify({ name: "Abi" })
```

* Required before sending JSON in request body

---

## `response.ok`

* Boolean (`true` / `false`)
* `true` if HTTP status is **200–299**

```js
if (response.ok) {}
```

---

## `response.json`

* Converts response body → JS object
* Returns a **Promise**

```js
response.json().then(data => {})
```

---

## `then`

* Runs when Promise **fulfills**

```js
fetch(url).then(res => {})
```

* Can chain multiple `.then()`

---

## `catch`

* Runs when Promise **rejects**

```js
.catch(error => console.error(error))
```

* Handles network / logic errors

---

## Full mini example (connects everything)

```js
fetch("/api/data", {
  method: "POST",
  headers: {
    "Content-Type": "application/json"
  },
  body: JSON.stringify({ id: 1 })
})
.then(response => {
  if (!response.ok) throw "Request failed";
  return response.json();
})
.then(data => console.log(data))
.catch(error => console.error(error));
```

---

## pagination

$('#list').pagination({...}) syntax is typically used in jQuery to initialize pagination plugins (like List.js) on a container element. It divides large datasets into smaller, manageable pages by manipulating HTML structures (e.g., <ul> or <div>) and configuring parameters like page size, navigation controls, and CSS classes to display data efficiently. 
Commonly Configured Pagination Options:

    page (or itemsPerPage): Number of items to display per page.
    currentPage           : The active page on initialization.
    container (or similar): The selector for the pagination navigation buttons (e.g., <div id="pagination"></div>).
    cssClass              : Custom CSS classes for styling pagination links and the container.
    Callbacks              : Functions to execute on page change, often used to update content dynamically, such as calling an API or filtering the DOM. 

% CODE
// Example using List.js pagination
var options = {
    valueNames: [ 'name', 'category' ],
    page: 5,
    pagination: true // Enables pagination
};
var userList = new List('users', options);
