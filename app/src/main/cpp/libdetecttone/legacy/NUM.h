#ifndef _NUM_h_
#define _NUM_h_
/* NUM.h
** Transform from NUM.h/c in Praat 5.0.20
** Provide some numerical calculation fuctions
**
**
** Author: Chunming Wei
** Data: 2008.05.12, created
** CCNT lab ZJU
*/

#pragma once
#include <stdio.h>
#include <math.h>
//#include "Common.h"

#define NUMpi  3.14159265358979323846264338328
#define NUMlog2e  1.44269504088896340735992468100
#define NUMundefined  HUGE_VAL

#define NUM_VALUE_INTERPOLATE_NEAREST  0
#define NUM_VALUE_INTERPOLATE_LINEAR  1
#define NUM_VALUE_INTERPOLATE_CUBIC  2
// Higher values than 2 yield a true sinc interpolation. Here are some examples:
#define NUM_VALUE_INTERPOLATE_SINC70  70
#define NUM_VALUE_INTERPOLATE_SINC700  700

#define NUMlog2(x)  (log (x) * NUMlog2e)

struct improve_params {
	int depth;
	double *y;
	long ixmax;
	int isMaximum;
};

//class NUM
//{
//public:
//	/// Default construction
//	NUM(void);
//	/// Default destruction
//	~NUM(void);
double NUMbessel_i0_f (double x);

double NUM_interpolate_sinc (double y [], long nx, double x, long maxDepth);

#define NUM_PEAK_INTERPOLATE_NONE  0
#define NUM_PEAK_INTERPOLATE_PARABOLIC  1
#define NUM_PEAK_INTERPOLATE_CUBIC  2
#define NUM_PEAK_INTERPOLATE_SINC70  3
#define NUM_PEAK_INTERPOLATE_SINC700  4

double NUMimproveExtremum (double *y, long nx, long ixmid, int interpolation, double *ixmid_real, int isMaximum);

double NUMimproveMaximum (double *y, long nx, long ixmid, int interpolation, double *ixmid_real);

double NUMimproveMinimum (double *y, long nx, long ixmid, int interpolation, double *ixmid_real);
//};

/* End of file NUM.h */
#endif
