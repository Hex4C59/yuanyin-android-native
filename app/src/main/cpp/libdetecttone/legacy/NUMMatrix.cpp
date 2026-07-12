#include "NUMMatrix.h"

NUMMatrix::NUMMatrix()
{
}

NUMMatrix::~NUMMatrix()
{
}

void * NUMMatrix::Alloc_matrix(long elementSize, long row1, long row2, long col1, long col2)
{
	long i;
	long nrow = row2 - row1 + 1;
	long ncol = col2 - col1 + 1;
	long colSize = ncol * elementSize;
	char **result, **dum;

	assert( sizeof(char) == 1);
	for(;;)
	{
		if( !( result = (char **)malloc( nrow * sizeof (char *) ) ) )
			return NULL;
			//return E_MEM_ALLOC;

		if( result -= row1) break;
		(void)realloc(result + row1, 1);
	}

	for(;;)
	{
		if( !( result[row1] = (char *)calloc( nrow * ncol, elementSize ) ) )
		{
			dum = result + row1;
			free(dum);
			return NULL;
			//return E_MEM_ALLOC;
		}

		if( result[row1] -= col1 * elementSize ) break;
		(void)realloc(result[row1] + col1 * elementSize, 1);
	}

	for (i = row1 + 1; i <= row2; i++) result [i] = result [i - 1] + colSize;
	//m_Z = (double **)result;
	//result = NULL;

	return result;
	//return S_SUCC;
}

void NUMMatrix::Free_matrix(long elementSize, void *m, long row1, long col1)
{
	char *dum1, **dum2;
	if (! m) return;
	dum1 = ((char **) m) [row1] + col1 * elementSize;
	free(dum1);
	dum1 = NULL;
	dum2 = (char **) m + row1;
	free(dum2);
	dum2 = NULL;
	//if( m != NULL )
	//{
	//	//char *dum1;
	//	//char **dum2;
	//	if( *m_Z )
	//	{
	//		//char *dum1;
	//		char * dum1 = ((char **) m_Z) [row1] + col1 * sizeof(double);
	//		free(dum1);
	//		dum1 = NULL;
	//	}

	//	char ** dum2 = (char **) m_Z + row1;
	//	free(dum2);
	//	dum2 = NULL;
	//}
	//return S_SUCC;
}

void * NUMMatrix::Alloc_vector(long elementSize, long lo, long hi)
{
	char * result;
	assert(sizeof(char) == 1);
	for(;;)
	{
		if( !(result = (char *)calloc(hi - lo + 1, elementSize)) )
			return NULL;
		if (result -= lo * elementSize) break;
		(void) realloc (result + lo * elementSize, 1);
	}

	//m_Frame->candidate = (Pitch_Candidate *)result;
	//result = NULL;

	return result;
}

void NUMMatrix::CopyElements_vector(long elementSize, void *v, void *to, long lo, long hi)
{
	long offset = lo * elementSize;
	assert (v != NULL && to != NULL);
	if (hi >= lo) memcpy ((char *) to + offset, (char *) v + offset, (hi - lo + 1) * elementSize);
}

void NUMMatrix::Free_vector(long elementSize, void *v, long lo)
{
	char *dum;
	if (! v) return;
	dum = (char *) v + lo * elementSize;
	free(dum);
	dum = NULL;
}
