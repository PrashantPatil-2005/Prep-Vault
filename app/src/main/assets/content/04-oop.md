# OOP
## Class vs object
A class is the blueprint; an object is an instance with its own state.
- Fields hold state, methods define behaviour
- A constructor initialises a new object
- Static members belong to the class, not an instance

## Encapsulation
Keep data private and expose behaviour, so the object can protect its own rules.
- Access modifiers control visibility
- Getters and setters alone are not encapsulation
- Lets internals change without breaking callers

## Abstraction
Show what something does and hide how it does it.
- Achieved with interfaces and abstract classes
- Callers depend on a contract
- Encapsulation hides data; abstraction hides complexity

## Inheritance
A subclass reuses and extends a superclass in an "is-a" relationship.
- Risk: fragile base class and deep hierarchies
- Java and Kotlin allow one superclass but many interfaces
- The diamond problem comes from multiple class inheritance

## Polymorphism
One interface, many behaviours.
- Compile time: overloading
- Run time: overriding, chosen by the actual object type
- Removes long if or switch chains on type

## Overloading vs overriding
Overloading is the same name with different parameters; overriding replaces an inherited method with the same signature.
- Overloads are resolved at compile time
- Overrides are resolved at run time
- Return type alone cannot overload

## Interface vs abstract class
An interface is a contract a class can have many of; an abstract class is a partial implementation with state, and you get only one.
- Interfaces can have default methods but no instance fields
- Use abstract class for shared state and code
- Use interface for capabilities

## Composition over inheritance
Build behaviour by holding other objects instead of extending them.
- "Has-a" instead of "is-a"
- Parts can be swapped at run time
- Avoids inheriting methods you do not want

## Association, aggregation, composition
All describe "uses" links; they differ in ownership and lifetime.
- Association: objects know each other
- Aggregation: whole has parts that can live on their own
- Composition: parts die with the whole

## SOLID: S and O
Single responsibility: one reason to change. Open/closed: extend behaviour without editing tested code.
- Split classes that mix concerns
- Add a new implementation instead of a new branch
- Do not abstract before there is a need

## SOLID: L, I and D
Subtypes must be usable as their base type; prefer small interfaces; depend on abstractions, not concrete classes.
- Square extending Rectangle is the classic Liskov violation
- Fat interfaces force empty methods
- Dependency injection supplies the dependency from outside

## Singleton
One instance with a global access point.
- Needs care for thread safety; Kotlin object handles it
- Hides dependencies and makes testing harder
- Prefer injecting a single instance

## Factory and Builder
A factory decides which object to create; a builder assembles a complex object step by step.
- Factory hides concrete classes
- Builder avoids long constructor parameter lists
- Kotlin named and default arguments often replace builders

## Observer
Subscribers are notified when a subject changes.
- Basis of event listeners, LiveData and Flow
- Loose coupling between publisher and subscribers
- Forgetting to unsubscribe leaks memory

## Strategy
Swap interchangeable algorithms behind one interface.
- Example: different payment or sorting methods
- A function type is often enough in Kotlin
- Follows open/closed

## Adapter and Decorator
Adapter makes an incompatible interface fit; decorator adds behaviour by wrapping the same interface.
- Decorators stack, like buffered input streams
- Facade simplifies a whole subsystem
- Proxy controls access to an object

## equals and hashCode
Objects that are equal must return the same hash code, or hash-based collections break.
- Override both together
- Do not mutate fields used in hashing while the object is in a set or map
- Data classes generate them

## Immutability
An immutable object never changes after construction, so it is safe to share.
- Thread safe without locks
- Safe as a map key
- Java String is the familiar example
