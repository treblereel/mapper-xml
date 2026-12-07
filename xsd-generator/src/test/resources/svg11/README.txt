SVG 1.1 as XML Schema, for generating SVG classes, alone or inside DITA 1.3.

The modules come from the DITA 1.3 package (technicalContent/xsd/svg/svg11), where they
are a conversion of the SVG 1.1 DTD. The package uses them only through svg11.xsd, which
there is a stub: one <svg> element with <xs:any processContents="skip">.

Changes made here:
- svg11.xsd includes every module instead of being a stub.
- Every module is in the SVG namespace: the attribute groups the conversion put in no
  namespace (local.xsd and the *-attrib.xsd files) or in the XML namespace
  (svg-core-attrib.xsd) are moved there, imports of them became includes, and
  references to them use the svg: prefix. Two modules gained a missing include.
- xml:base, xml:lang and xml:space are referenced from xml.xsd (the W3C schema of the
  XML namespace, from the DITA package) instead of being redeclared.

With these, the schema no longer clashes with DITA, whose components are in no namespace
and which imports xml.xsd itself. The content models still violate Unique Particle
Attribution, as in the original conversion: validators need schema-full-checking off.

catalog.xml maps DITA's "svg/svg11/svg11.xsd" to this svg11.xsd; give it before the DITA
catalog: --catalog svg11/catalog.xml --catalog dita13/catalog.xml

samples/ holds SVG documents; 04-filter-anim.svg is not valid: in this schema
<foreignObject> is allowed only inside <switch>.
