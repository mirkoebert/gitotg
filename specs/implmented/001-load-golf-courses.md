# SPEC: Load All Golf Courses

## Goal
Provide Data for all Golf Courses 

## Desired behavior
Create a new package for this feature: 'courses' and put all implementation of this feature in
create a class 'GolfCourseOs' that have following fields: name and id type.
Load all golf courses from json file 'src/main/resources/golfplaetze.json' after startup.
Create a list of 'GolfCourseOs' from that json
Build a Service that provide a list that contains all elements of type 'GolfCourseOs'


Don't touch any existing classes or tests.

## Acceptance criteria
Write test first.

- Load file
- get list from service
- search for entry with name 'Golfplatz Tessin'
- the id of this element is 22068593
