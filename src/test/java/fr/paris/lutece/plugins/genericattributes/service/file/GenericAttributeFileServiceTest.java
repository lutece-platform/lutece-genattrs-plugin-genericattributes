/*
 * Copyright (c) 2002-2026, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.genericattributes.service.file;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.test.LuteceTestCase;
import jakarta.inject.Inject;

/**
 * The file store providers of the configuration are found by entry type, and the file attached to a question keeps one fixed provider.
 */
public class GenericAttributeFileServiceTest extends LuteceTestCase
{
    @Inject
    private GenericAttributeFileService _genericAttributeFileService;

    @Test
    public void testThePropertyGivesTheProviderOfItsEntryType( )
    {
        assertEquals( "default", GenericAttributeFileService.getEntryTypeOfProperty( "genericattributes.filestoreservice.default" ) );
        assertEquals( "entryTypeFile", GenericAttributeFileService.getEntryTypeOfProperty( "genericattributes.filestoreservice.entryTypeFile" ) );
        assertNull( GenericAttributeFileService.getEntryTypeOfProperty( "genericattributes.filestoreservice." ) );
        assertNull( GenericAttributeFileService.getEntryTypeOfProperty( "genericattributes.filestoreserviceother" ) );
        assertNull( GenericAttributeFileService.getEntryTypeOfProperty( null ) );
    }

    @Test
    public void testWithoutPropertyTheDefaultProviderOfTheCoreIsUsed( )
    {
        // genericattributes.filestoreservice.default is shipped empty
        assertEquals( "defaultDatabaseFileStoreProvider", _genericAttributeFileService.getFileStoreProviderName( ) );
        assertEquals( "defaultDatabaseFileStoreProvider", _genericAttributeFileService.getFileStoreProviderName( "entryTypeFile" ) );
    }

    @Test
    public void testTheFileOfAQuestionKeepsOneFixedProvider( )
    {
        assertEquals( "defaultDatabaseFileStoreProvider", _genericAttributeFileService.getQuestionFileStoreProviderName( ) );
    }
}
