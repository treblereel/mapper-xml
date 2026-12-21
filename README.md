[![GitHub license](https://img.shields.io/github/license/treblereel/mapper-xml)](https://github.com/treblereel/mapper-xml/blob/main/LICENSE)
![Sonatype Nexus (Releases)](https://img.shields.io/nexus/r/org.treblereel.gwt.xml.mapper/processor?server=https%3A%2F%2Foss.sonatype.org&style=plastic)
![Gitter](https://img.shields.io/gitter/room/vertispan/j2cl)
[![Java CI with Maven](https://github.com/treblereel/mapper-xml/actions/workflows/maven.yml/badge.svg)](https://github.com/treblereel/mapper-xml/actions/workflows/maven.yml)



# mapper-xml
**mapper-xml** is an annotation-processor-based XML mapper that works both on the client side - GWT and J2CL - and on the JVM side with "Code-first" approach.

mapper-xml is a relaxed implementation of the Jakarta JAXB specification, which means that it is not 100% compatible with the JAXB specification.

## Maven

Artifacts are published to Maven Central: https://mvnrepository.com/artifact/org.treblereel.gwt.xml.mapper


## Installing mapper-xml:

1. Add relevant dependencies to the `pom` file:

    1.1. Add the following dependencies:
    
    - For the JRE environment, add the StAX implementation used on the JVM (not needed for GWT2/J2CL):

    ```xml
    <dependency>
      <groupId>com.fasterxml.woodstox</groupId>
      <artifactId>woodstox-core</artifactId>
      <version>6.2.1</version>
    </dependency>
    ```

    1.2. For both JRE and GWT2/J2CL environments, add the API and annotation processor dependencies:
    
    ```xml
    <dependency>
      <groupId>org.treblereel.gwt.xml.mapper</groupId>
      <artifactId>api</artifactId>
      <version>0.11</version>
    </dependency>
    <dependency>
      <groupId>org.treblereel.gwt.xml.mapper</groupId>
      <artifactId>processor</artifactId>
      <version>0.11</version>
      <scope>provided</scope>
    </dependency>
    ```
    
    > In case you use GWT2, add the `inherits` directive to your `gwt.xml` file:

    ```xml
      <inherits name="org.treblereel.gwt.xml.mapper.Mapper"/>
    ```

2. Annotate POJOs with the @XMLMapper annotation:

    ```java
    import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;
    
    @XMLMapper
    public class Person {
    
        private String firstName;
        private String lastName;
    
        public String getFirstName() {
            return firstName;
        }
    
        public void setFirstName(String firstName) {
            this.firstName = firstName;
        }
    
        public String getLastName() {
            return lastName;
        }
    
        public void setLastName(String lastName) {
            this.lastName = lastName;
        }
    }
    ```
Setup is complete.

## Using XML mapper

The annotation processor will generate the XML mapper for the `Person` class.

Example of serializing `Person` to `XML`:

```java
  Person_XMLMapperImpl mapper = Person_XMLMapperImpl.INSTANCE;

  Person person = new Person();
  person.setFirstName("FirstName");
  person.setLastName("LastName");

  String result = mapper.write(person);
  // <?xml version='1.0' encoding='UTF-8'?><Person><firstName>FirstName</firstName><lastName>LastName</lastName></Person>
```

Both `write` and `read` throw `javax.xml.stream.XMLStreamException`.

Example of deserializing to POJO:

```java
  Person person1 = mapper.read(result);
```

## Records

A `record` is mapped like a class, on the JVM, in GWT2 and in J2CL. Its components are the properties: put the
annotations on the components, the compiler passes them on. No setters or no-arg constructor are needed: the
components are read first and the record is created once, by its canonical constructor.

```java
@XMLMapper
@XmlRootElement(name = "point")
public record Point(@XmlAttribute int x, @XmlElement(name = "why") int y, @XmlTransient String label) {}

// <point x="1"><why>2</why></point>
```

A component that is missing from the document, or `xsi:nil`, gets `null` or the default of its primitive type.
An exception thrown by the constructor is reported as an `XMLDeserializationException`. A record can be an
`@XmlID` target, but an `@XmlIDREF` component is rejected at compile time: references are resolved after the
whole document is read, when the record already exists. The annotation processor needs JDK 17 to run; the
library itself stays Java 8 compatible.

## Supported annotations and data types:

Supported `JAXB` annotations:

* [@XmlAttribute](#xmlattribute)
* [@XmlElement](#xmlelement)
* [@XmlCData](#xmlcdata)
* [@XmlTransient](#xmltransient)
* [@XmlRootElement](#xmlrootelement)
* [@XmlType](#xmltype)
* [@XmlElementWrapper](#xmlelementwrapper)
* [@XmlSchema](#xmlschema)
* [@XmlNs](#xmlns)
* [@XmlSeeAlso](#xmlseealso)
* [@XmlElements](#xmlelements)
* [@XmlElementRefs](#xmlelementrefs)
* [@XmlElementRef](#xmlelementrefs)
* [@XmlJavaTypeAdapter](#xmljavatypeadapter)
* [@XmlValue](#xmlvalue)
* [@XmlEnumValue](#xmlenumvalue)
* [@XmlMixed](#xmlmixed)
* [@XmlAnyElement](#xmlanyelement)
* [@XmlAnyAttribute](#xmlanyattribute)
* XmlID / XmlIDREF
* XmlNsForm
* XmlAccessorType
* XmlAccessType

Supported data types:

```java
    //primitives and boxed
    public String stringField;
    public byte byteField;
    public Byte boxedByteField;
    public short shortField;
    public Short boxedShortField;
    public int intField;
    public Integer boxedIntField;
    public long longField;
    public Long boxedLongField;
    public double doubleField;
    public Double boxedDoubleField;
    public float floatField;
    public Float boxedFloatField;
    public boolean booleanField;
    public Boolean boxedBooleanField;
    public char charField;
    public Character boxedCharField;
    
    //special types
    public BigInteger bigIntegerField;
    public BigDecimal bigDecimalField;
    public Date dateField;
    public java.sql.Date sqlDateField;
    public Time timeField;
    public Timestamp timestampField;
    public UUID uui;

    //Enums
    public Enum enumField;

    //1 dimensional primitives arrays
    public byte[] byteFieldArray;
    public short[] shortFieldArray;
    public int[] intFieldArray;
    public long[] longFieldArray;
    public double[] doubleFieldArray;
    public float[] floatFieldArray;
    public boolean[] booleanFieldArray;
    public char[] charFieldArray;

    //2 dimensional primitives arrays
    public byte[][] byteFieldArray2d;
    public short[][] shortFieldArray2d;
    public int[][] intFieldArray2d;
    public long[][] longFieldArray2d;
    public double[][] doubleFieldArray2d;
    public float[][] floatFieldArray2d;
    public boolean[][] booleanFieldArray2d;
    public char[][] charFieldArray2d;

    //1 dimensional Boxed arrays
    public String[] stringFieldArray;
    public Byte[] boxedByteFieldArray;
    public Short[] boxedShortFieldArray;
    public Integer[] boxedIntFieldArray;
    public Long[] boxedLongFieldArray;
    public Double[] boxedDoubleFieldArray;
    public Float[] boxedFloatFieldArray;
    public Boolean[] boxedBooleanFieldArray;
    public Character[] boxedCharFieldArray;
    
    //1 dimensional special types arrays
    public BigInteger[] bigIntegerFieldArray;
    public BigDecimal[] bigDecimalFieldArray;
    public Date[] dateFieldArray;
    public java.sql.Date[] sqlDateFieldArray;
    public Time[] timeFieldArray;
    public Timestamp[] timestampFieldArray;

    //2 dimensional boxed arrays
    public String[][] stringFieldArray2d;
    public Byte[][] boxedByteFieldArray2d;
    public Short[][] boxedShortFieldArray2d;
    public Integer[][] boxedIntFieldArray2d;
    public Long[][] boxedLongFieldArray2d;
    public Double[][] boxedDoubleFieldArray2d;
    public Float[][] boxedFloatFieldArray2d;
    public Boolean[][] boxedBooleanFieldArray2d;
    public Character[][] boxedCharFieldArray2d;
    
    //collections
    public AbstractCollection<String> abstractCollection;
    public AbstractList<String> abstractList;
    public AbstractQueue<String> abstractQueue;
    public AbstractSequentialList<String> abstractSequentialList;
    public AbstractSet<String> abstractSet;
    public ArrayList<String> arrayList;
    public Collection<String> collection;
    public EnumSet<AnEnum> enumSet;
    public HashSet<String> hashSet;
    public Iterable<String> iterable;
    public LinkedHashSet<String> linkedHashSet;
    public LinkedList<String> linkedList;
    public List<String> list;
    public PriorityQueue<String> priorityQueue;
    public Queue<String> queue;
    public Set<String> set;
    public SortedSet<String> sortedSet;
    public Stack<String> stack;
    public TreeSet<String> treeSet;
    public Vector<String> vector;
    
    //Maps
    public AbstractMap<String, String> abstractMap;
    public EnumMap<AnEnum, Integer> enumMap;
    public HashMap<Integer, Double> hashMap;
    public IdentityHashMap<Long, Date> identityHashMap;
    public LinkedHashMap<Double, AnEnum> linkedHashMap;
    public Map<Short, Time> map;
    public SortedMap<String, Short> sortedMap;
    public TreeMap<String, BigInteger> treeMap;
    
    public AnotherBean anotherBean;
```
    
## Annotations:
    
### @XmlAttribute
@XmlAttribute defines the field that will be mapped as an attribute instead of an element. Name value can be used to override the attribute name.

Java:
```java
    @XmlAttribute(name = "_id")
    private int id;
```
XML:
```xml
    <Person _id="111" />
```
    
### @XmlElement
@XmlElement defines the actual XML element name that will be used.

Java:
```java
    @XmlElement(name = "_id")
    private int id;
```
XML:
```xml
    <Person><_id>111</_id></Person>
```

### @XmlCData
@XmlCData defines the field that will be mapped as a CDATA section. Use it with String fields.

Java:
```java
    @XmlCData
    private String id;
```  
XML:
```xml
    <Person><id><![CDATA[111]]></id><firstName>FirstName</firstName><lastName>LastName</lastName></Person>
```

### @XmlTransient
@XmlTransient annotates fields that we don't want to include in the future XML file. It's also possible to use the transient modifier.

Java:
```java
    @XmlTransient
    private String id;
``` 
```java
    private transient String id;
``` 

### @XmlRootElement
The name of the root XML element is derived from the class name. We can also specify the name of the root element of the XML using its name attribute.

Java:
```java
    @XmlRootElement(name = "person")
    public class Person {
```
    
XML:
```xml
    <person><id>1</id><firstName>FirstName</firstName><lastName>LastName</lastName></person>
```
    
Namespace is used to add the `xmlns` declaration to the element.

Java:
```java
    @XmlRootElement(name = "person", namespace = "https://my.namespace")
    public class Person {
```
XML:
```xml
<person xmlns="https://my.namespace"><id>1</id><firstName>FirstName</firstName><lastName>LastName</lastName></person>
```
     
### @XmlType
@XmlType defines the order in which the fields are written in the XML file.

Java:
```java
    @XMLMapper
    @XmlType(propOrder = {"lastName", "firstName","id"})
    public class Person {

    @XmlCData
     private String id;
     private String firstName;
     private String lastName;
```
XML:
```xml
  <Person><lastName>LastName</lastName><firstName>FirstName</firstName><id><![CDATA[111]]></id></Person>
```

### @XmlElementWrapper  
@XmlElementWrapper generates a wrapper element around XML elements.

Java:
```java
    @XmlElementWrapper(name = "names")
    private List<String> name;
```
XML:
```xml
  <names><name>A</name><name>B</name></names>
```

### @XmlSchema

@XmlSchema is used on the package to set a default `namespace` attribute and specify that all elements in the package are qualified with the `namespace`. This information is specified in a special Java source file: `package-info.java`.
 
Java:

```java
    @XmlSchema(namespace = "http://www.omg.org/bpmn20")
package org.treblereel.gwt.xml.mapper.client.tests.beans.simple;

import jakarta.xml.bind.annotation.XmlSchema;
```
     
XML:
```xml
  <Person xmlns="http://www.omg.org/bpmn20">
```

Sometimes it's necessary to add `xsi:schemaLocation` to the root element. An example:

Java:

```java
     @XmlSchema(namespace = "http://www.omg.org/bpmn20",
        xmlns = {
                @XmlNs(prefix = "xsi", namespaceURI = "http://www.w3.org/2001/XMLSchema-instance"),
                @XmlNs(prefix = "drools", namespaceURI = "http://www.jboss.org/drools")
        },
        location =
                "http://www.jboss.org/drools "
)
package org.treblereel.gwt.xml.mapper.client.tests.beans.simple;

import jakarta.xml.bind.annotation.XmlNs;
import jakarta.xml.bind.annotation.XmlSchema;
```
     
XML:
```xml
  <Person xmlns="http://www.omg.org/bpmn20" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns:drools="http://www.jboss.org/drools" xsi:schemaLocation="http://www.jboss.org/drools ">
```

@XmlType can be used to override the `namespace` declaration.
     
```java
    @XmlType(namespace = "http://www.example.org/type")
```

### @XmlNs
@XmlNs is used to add additional `namespace` declarations in @XmlSchema;

Java:

```java
     @XmlSchema(namespace = "http://www.omg.org/bpmn20",
        xmlns = {
                @XmlNs(prefix = "drools", namespaceURI = "http://www.jboss.org/drools")
        }
)
package org.treblereel.gwt.xml.mapper.client.tests.beans.simple;

import jakarta.xml.bind.annotation.XmlNs;
import jakarta.xml.bind.annotation.XmlSchema;
```
     
XML:
```xml
     <Person xmlns="http://www.omg.org/bpmn20" xmlns:drools="http://www.jboss.org/drools">
```

### @XmlSeeAlso
@XmlSeeAlso instructs a marshaller to also bind other classes when binding this class. Subclasses must be annotated with @XmlRootElement.

Java:
```java
    @XmlSeeAlso({Dog.class,Cat.class})
    class Animal {}
    class Dog extends Animal {}
    class Cat extends Animal {}
    
    public class SomeClass {
        private Animal animal;
    }
```

XML:
```xml
     <animal xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:type="Dog">
```

### @XmlElements
@XmlElements lists the types a property can hold and gives each its own element name, so the type is told by the
tag name instead of `xsi:type`. It works on single properties and on collections.

Java: 
```java
    @XmlElements({
      @XmlElement(name = "circle", type = Circle.class),
      @XmlElement(name = "square", type = Square.class)
    })
    private List<Shape> shapes;
```
     
XML:
```xml
  <drawing><circle><radius>2</radius></circle><square><side>3</side></square></drawing>
```

`@XmlElement`, `@XmlElementRef` and `@XmlJavaTypeAdapter` are repeatable, so the container can be left out:

```java
    @XmlElement(name = "circle", type = Circle.class)
    @XmlElement(name = "square", type = Square.class)
    private List<Shape> shapes;
```

### @XmlElementRefs
Compared to an element property (property with @XmlElement annotation), a reference property has a different substitution semantics. When a subclass is assigned to a property, an element property produces the same tag name with @xsi:type, whereas a reference property produces a different tag name (the tag name that's on the subclass.)

Java:
```java
    @XmlElementRefs({
    @XmlElementRef(name = "_Address1", type = Address.class),
    @XmlElementRef(name = "_Address2", type = Address2.class),
    @XmlElementRef(name = "_Address3", type = Address3.class)
    })
    private List<IAddress> iAddressListRef;

    ... iAddressListRef.add(new Address("AAAA"))
```
    
XML:
```xml
  <_Address1>
    <address>AAAA</address>
  </_Address1>
```

### @XmlJavaTypeAdapter
Use an adapter that implements XmlAdapter for custom marshaling.
* field
* type
* package, from within XmlJavaTypeAdapters

Java:
```java
  @XmlJavaTypeAdapter(MyTestBeanValueAdapter.class)
  private MyCustomBean value;
```

```java
public class MyTestBeanValueAdapter extends XmlAdapter<MyCustomBeanType, MyCustomBean> {

  @Override
  public MyCustomBean unmarshal(MyCustomBeanType v) throws Exception {
    return new MyCustomBean(v);
  }

  @Override
  public MyCustomBeanType marshal(MyCustomBean v) throws Exception {
    return new MyCustomBeanType(v);
  }
}
```

### @XmlValue
Enables mapping a class to a XML Schema complex type with a simpleContent or a XML Schema simple type.

Java:
```java
public class User {
  @XmlValue
  public String name;
}
```
XML:
```xml
<?xml version='1.0' encoding='UTF-8'?><User>testName</User>
```


### @XmlEnumValue
Maps an enum constant in Enum type to XML representation.

Java:
```java
  public enum Enums {
    @XmlEnumValue("1")
    ONE,
    TWO,
    @XmlEnumValue("_three")
    THREE,
    FOUR
  }
```
XML:
```xml
<?xml version='1.0' encoding='UTF-8'?><EnumBean><val>_three</val></EnumBean>
```

### @XmlMixed
Maps mixed content - text interleaved with elements - to a `List<Object>`. Text becomes `String` items,
elements become beans of the types listed in `@XmlElements`. A class can have only one `@XmlMixed` property.

Java:
```java
@XMLMapper
@XmlRootElement(name = "p")
public class P {
  @XmlAttribute public String id;

  @XmlMixed
  @XmlElements({@XmlElement(name = "b", type = B.class), @XmlElement(name = "i", type = I.class)})
  public List<Object> content;
}
```
XML:
```xml
<p id="1">Some <b>bold</b> and <i>italic</i> text</p>
```

### @XmlAnyElement
Keeps elements that the class does not map. Each one is read as an `XmlFragment` that holds its markup
and is written back unchanged. It can be combined with `@XmlMixed` and `@XmlElements`: known elements
become beans, the rest become fragments. A class can have only one `@XmlAnyElement` property.

Java:
```java
@XMLMapper
@XmlRootElement(name = "para")
public class Para {
  @XmlMixed
  @XmlAnyElement
  @XmlElements(@XmlElement(name = "b", type = Bold.class))
  public List<Object> content;
}
```
```java
Para para = Para_XMLMapperImpl.INSTANCE.read("<para>a<q>z</q>b<b>c</b></para>");
// content: "a", new XmlFragment("<q>z</q>"), "b", Bold
```

### @XmlAnyAttribute
Keeps attributes that the class does not map in a `Map<QName, String>`. Namespace declarations and
`xsi:` attributes are not put there.

Java:
```java
@XMLMapper
@XmlRootElement(name = "item")
public class Item {
  @XmlAttribute public String id;
  @XmlAnyAttribute public Map<QName, String> other;
  public String name;
}
```
XML:
```xml
<item xmlns:x="urn:x" id="1" color="red" x:size="L"><name>n</name></item>
```

## Keeping the document as it was read

By default the mapper writes properties in the order of the class and drops everything it does not map.
An editor usually needs the opposite: change a few values and write the rest back as it was. For that,
record the document while reading it and give the same `ElementOrder` to the writer:

```java
ElementOrder order = new ElementOrder();

Doc doc = Doc_XMLMapperImpl.INSTANCE.read(xml,
    DefaultXMLDeserializationContext.builder().recordOrder(order).build());

// ... change doc ...

String result = Doc_XMLMapperImpl.INSTANCE.write(doc,
    DefaultXMLSerializationContext.builder().keepOrder(order).build());
```

For the beans that were read this way the writer keeps:

* the order of elements and attributes;
* comments and processing instructions, including the ones before and after the root element, and the DOCTYPE;
* CDATA sections, where the text was not changed;
* namespace declarations where they were declared, and `xsi:schemaLocation` / `xsi:noNamespaceSchemaLocation`;
* entity and character references (`&nbsp;`, `&#160;`), where the text was not changed.

New beans and changed values are written as usual. The order is kept per bean instance, so the same
`ElementOrder` must be used for reading and writing; without `recordOrder` / `keepOrder` nothing changes.
References inside attribute values and inside `XmlFragment`s are written as plain text.

## Entities

Entities declared in the internal subset of the DOCTYPE are resolved on every platform:

```xml
<!DOCTYPE p [<!ENTITY co "ACME &amp; Co">]>
<p>&co;</p>
```

Entities that come from an external DTD (for example `&nbsp;` in DITA or XHTML) can be given to the reader
as a map; the internal subset takes precedence over it:

```java
Map<String, String> entities = new HashMap<>();
entities.put("nbsp", " ");
entities.put("mdash", "—");

P p = P_XMLMapperImpl.INSTANCE.read(xml,
    DefaultXMLDeserializationContext.builder().entities(entities).build());
```

External DTDs are never loaded. A reference to an entity that is declared neither in the document nor in
the map is an error.

## Generating the model from XSD

The `xsd-generator` module generates `@XMLMapper` classes from XML Schema files. It needs Java 17 to run;
the generated code is plain mapper-xml code and works on GWT, J2CL and the JVM.

```
Main --schema <file> [--schema <file>...] --out <dir>
  [--catalog <file>...] [--package <namespace>=<package>...]
  [--default-package <package>] [--simple-types typed|string]
  [--inline-single-use-types] [--opaque-namespace <uri>...] [--keep-unknown]
```

* `--schema` - a schema to generate from; schemas it includes or imports are followed.
* `--out` - the directory the sources are written to.
* `--catalog` - an XML catalog used to resolve schema locations.
* `--package` - the package for the types of a namespace; `--default-package` - for the rest.
* `--simple-types` - `typed` (default) maps simple types to Java types, `string` keeps their lexical form in
  `String`s for lossless round trips.
* `--inline-single-use-types` - folds a named type that is used only as the base of one other type into it.
* `--opaque-namespace` - elements of this namespace are kept as `XmlFragment`s instead of generating classes.
* `--keep-unknown` - adds `@XmlAnyElement` / `@XmlAnyAttribute` properties so elements and attributes that the
  schema does not declare survive a round trip.

Schemas that a schema includes (`xs:include`, same namespace) or imports (`xs:import`, another namespace)
are generated together with it. Each imported namespace either gets classes in its own package
(`--package <namespace>=<package>`) or, with `--opaque-namespace`, is kept as `XmlFragment`s. A catalog given
earlier wins, so a catalog can replace a schema that another one imports: DITA 1.3, for example, imports a stub
`svg11.xsd` that allows any content in `<svg>`; `xsd-generator/src/test/resources/svg11` holds a full SVG 1.1
schema and a catalog that puts it in place of the stub, so that SVG inside DITA gets classes too:

```
Main --catalog svg11/catalog.xml --catalog dita13/catalog.xml \
  --package http://www.w3.org/2000/svg=org.example.svg --default-package org.example.dita ...
```

An attribute with a `default` or `fixed` value keeps in its field only what the document has, so a document
is written as it was read, without the defaults. A `get...OrDefault()` method gives the value the schema
supplies when the document has none, as a validating parser would; DITA's `@class`, for example:

```java
P p = ...; // read from <p>text</p>
p.getClazz();          // null
p.getClazzOrDefault(); // "- topic/p "
```

The method is generated for string, boolean, numeric and enum attributes. An element that two schemas generate
into one class with different defaults (DITA's `shortdesc` in maps and in topics) gets none.

With Maven, run it before compilation with `exec-maven-plugin` and add the output directory as a source root:

```xml
<plugin>
  <groupId>org.codehaus.mojo</groupId>
  <artifactId>exec-maven-plugin</artifactId>
  <executions>
    <execution>
      <id>generate-xsd-model</id>
      <phase>generate-sources</phase>
      <goals>
        <goal>java</goal>
      </goals>
      <configuration>
        <mainClass>org.treblereel.gwt.xml.mapper.xsd.Main</mainClass>
        <arguments>
          <argument>--schema</argument>
          <argument>${project.basedir}/src/main/resources/library.xsd</argument>
          <argument>--default-package</argument>
          <argument>org.example.library</argument>
          <argument>--out</argument>
          <argument>${project.build.directory}/generated-sources/xsd</argument>
        </arguments>
      </configuration>
    </execution>
  </executions>
  <dependencies>
    <dependency>
      <groupId>org.treblereel.gwt.xml.mapper</groupId>
      <artifactId>xsd-generator</artifactId>
      <version>${mapper.version}</version>
    </dependency>
  </dependencies>
</plugin>
```

Add `${project.build.directory}/generated-sources/xsd` with `build-helper-maven-plugin` (`add-source`).
