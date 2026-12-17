## Feature: Metrics page showing metrics 'average stokes', 'average stokes per par 3', 'average stokes per par 4', 'average stokes per par 5'

### Goal
Add following metrics to page 'Metris'
- 'average stokes'
- 'average stokes per par 3'
- 'average stokes per par 4'
- 'average stokes per par 5'


## Implementation details
- all these metrics are calculated with a sliding window
- the sliding window is: last 10 played rounds
- if there are less then 10 played rounds, then return null
- these metrics type is Float
- Extend Legend on page 'Metrics'




## Technical notes
Affected files
src/main/resources/templates/gmetric/index.html

endpoints
URL: /gmetric
