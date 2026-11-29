# SPEC: Load All Golf Courses Detail from external REST service

## Goal
Provide details for a given Golf Course  

## Desired behavior
Package 'courses'
Create a new Service 'GolfCourseDetailsService'
Return a 'GolfCourse' for a given 'GolfCourseOs' 
Use GolfCourseOs.id + 3600000000 is the area.id in the query to openstreetmap

## Technical notes
curl example to query openstreetmap:

Create the class 'OpemStreetmapSecondaryController' that contains the rest call
`curl -s https://overpass-api.de/api/interpreter \
  -H 'User-Agent: giotg/1.0 (mirko@ebert-p.com)' \
  --data-urlencode 'data=[out:json][timeout:60]; area(id:3622068593)->.a; way["golf"="hole"](area.a); out tags;'`



use classes: 
- playedrounds/GolfCourse.java
- playedrounds/Hole.java

Mapping:
Hole.number = tags.ref
Hole.par = tags.par

## Acceptance criteria
Write test first.

Two files to mock the openstreetmap success response:
- src/test/resources/tessin.json
- src/test/resources/fischland.json

## test case: happy path
- Given GolfCourseOs: "Golfclub "Zum Fischland" e.V.", 22076080
- call service for details
- check if the use openstreetmap parameter area.id is 3622076080
- check if header is set
- check rest of the query
- the mock return the content of file src/test/resources/fischland.json
- the service return a playedrounds/GolfCourse.java


## test case: missing par values in result
- Given GolfCourseOs: "Golfplatz Tessin", 22068593
- call service for details
- check if the use openstreetmap parameter area.id is 3622068593
- check if header is set
- check rest of the query
- the mock return the content of file src/test/resources/tessin.json
- the service logs an error and returns null

## test case: timeout
- the service logs an error and returns null

## test case: wrong id
- the service logs an error and returns null
